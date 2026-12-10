
/* =========================
   SmartBite Shared Discounts
========================= */

export const PROMO_KEY = 'smartbiteActivePromotions';


function isPromotionWithinSchedule(promo) {
  const startDate = promo.startDate || '';
  const endDate = promo.endDate || '';

  // No schedule means the promotion is always date-eligible.
  if (!startDate && !endDate) {
    return true;
  }

  // An incomplete date range is invalid.
  if (!startDate || !endDate) {
    return false;
  }

  // Build today's date using local time.
  const now = new Date();

  const year = now.getFullYear();
  const month = String(now.getMonth() + 1).padStart(2, '0');
  const day = String(now.getDate()).padStart(2, '0');

  const today = `${year}-${month}-${day}`;

  // ISO date strings can be compared directly.
  return today >= startDate && today <= endDate;
}

export function loadActivePromotions() {
  try {
    const promotions = JSON.parse(
      localStorage.getItem(PROMO_KEY) || '[]'
    );

    return Array.isArray(promotions)
      ? promotions.filter(promo =>
          promo.active === true &&
          isPromotionWithinSchedule(promo)
        )
      : [];

  } catch (error) {
    console.error('Unable to load promotions:', error);
    return [];
  }
}


export async function syncBackendPromotions() {
  const response = await fetch(`${import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api'}/promotions`);

  if (!response.ok) {
    throw new Error('Unable to load promotions from backend.');
  }

  const promotions = await response.json();

  const menuIdByFoodId = {
    F001: 1,  // Chicken Rice
    F002: 2,  // Nasi Lemak
    F009: 9,  // French Fries
    F012: 12  // Iced Milo
  };

  const normalized = promotions.map(promo => {
    const rawItemId = String(promo.itemId || '').toUpperCase();

    let itemId;

    if (rawItemId === 'ALL') {
      itemId = 'ALL';
    } else if (rawItemId) {
      itemId =
        menuIdByFoodId[rawItemId] ||
        Number(rawItemId.replace('F', ''));
    }

    return {
      ...promo,
      itemId,
      itemIds: promo.itemIds
        ? promo.itemIds.split(',').filter(Boolean).map(id => {
            const foodId = id.toUpperCase();

            return menuIdByFoodId[foodId] ||
              Number(foodId.replace('F', ''));
          })
        : undefined
    };
  });

  localStorage.setItem(PROMO_KEY, JSON.stringify(normalized));

  return normalized.filter(promo =>
    promo.active === true &&
    isPromotionWithinSchedule(promo)
  );
}


function roundMoney(value) {
  return Math.round((value + Number.EPSILON) * 100) / 100;
}

export function calculateCartDiscounts(items = [], addOnTotal = 0) {

  const promotions = loadActivePromotions();

  const subtotal = items.reduce(
    (sum, item) =>
      sum + Number(item.price || 0) * Number(item.quantity || 0),
    0
  );

  const safeAddOns = Number(addOnTotal) || 0;

  // Track quantities so the same unit cannot receive
  // both a bundle discount and an item discount.
  const remainingQuantities = new Map();
  const itemById = new Map();

  items.forEach((item) => {
    const id = Number(item.id);

    remainingQuantities.set(
      id,
      (remainingQuantities.get(id) || 0) +
        Number(item.quantity || 0)
    );

    itemById.set(id, item);
  });

  let bundleDiscount = 0;
  let itemDiscount = 0;
  let orderDiscount = 0;

  const appliedPromotions = [];

  // 1. Apply bundle promotions first
  promotions
    .filter((promo) => promo.type === 'bundle')
    .forEach((promo) => {

      const ids = (promo.itemIds || []).map(Number);

if (
  ids.length < 2 ||
  ids.some(id => !Number.isFinite(id))
) return;

      if (ids.length < 2) return;

      const pairCount = Math.min(
        ...ids.map((id) => remainingQuantities.get(id) || 0)
      );

      if (pairCount <= 0) return;

      const originalBundlePrice = ids.reduce(
        (sum, id) =>
          sum + Number(itemById.get(id)?.price || 0),
        0
      );

      const savingPerBundle = Math.max(
        0,
        originalBundlePrice - Number(promo.bundlePrice || 0)
      );

      const saving = savingPerBundle * pairCount;

      if (saving <= 0) return;

      bundleDiscount += saving;

      ids.forEach((id) => {
        remainingQuantities.set(
          id,
          (remainingQuantities.get(id) || 0) - pairCount
        );
      });

      appliedPromotions.push(
        `${promo.name} (save RM ${roundMoney(saving).toFixed(2)})`
      );
    });

  
  // 2. Apply the best eligible item discount.
  // ALL promotions apply to every eligible food item.
  const itemPromotions = promotions.filter(
    promo =>
      promo.type === 'item' &&
      Number(promo.percent) > 0
  );

  const itemIds = [...remainingQuantities.keys()];

  itemIds.forEach(itemId => {
    const quantity = remainingQuantities.get(itemId) || 0;
    const item = itemById.get(itemId);

    if (!item || quantity <= 0) return;

    const candidates = itemPromotions.filter(promo => {
      const promoItemId = String(promo.itemId || '').toUpperCase();

      return (
        promoItemId === 'ALL' ||
        Number(promo.itemId) === itemId
      );
    });

    if (candidates.length === 0) return;

    // Use the highest percentage discount.
    const bestPromotion = candidates.sort(
      (a, b) => Number(b.percent) - Number(a.percent)
    )[0];

    const unitDiscount = Math.min(
      Math.max(0, Number(item.price)),
      Math.max(
        0,
        Number(item.price) * Number(bestPromotion.percent) / 100
      )
    );

    const saving = roundMoney(unitDiscount * quantity);

    if (saving <= 0) return;

    itemDiscount += saving;

    remainingQuantities.set(itemId, 0);

    appliedPromotions.push(
      `${bestPromotion.name} (save RM ${saving.toFixed(2)})`
    );
  });


  // 3. Apply at most one order-level discount.
  // Supports percentage discounts and fixed amount discounts.

  const orderCandidates = promotions.filter(
    promo =>
      (promo.type === 'order' || promo.type === 'fixed') &&
      subtotal + safeAddOns >= Number(promo.minSpend || 0)
  );

  const amountBeforeOrderDiscount = Math.max(
    0,
    subtotal + safeAddOns - bundleDiscount - itemDiscount
  );

  const bestOrderPromotion = orderCandidates
    .map((promo) => {

      let requestedSaving;

      if (promo.type === 'fixed') {
        requestedSaving = Number(
          promo.amount ?? promo.value ?? promo.percent ?? 0
        );
      } else {
        requestedSaving =
          amountBeforeOrderDiscount *
          Number(promo.percent || 0) / 100;
      }

      const maxDiscount = Number(promo.maxDiscount || 0);

      const saving = Math.min(
        Math.max(0, requestedSaving),
        amountBeforeOrderDiscount,
        maxDiscount > 0 ? maxDiscount : Infinity
      );

      return { promo, saving };
    })
    .sort((a, b) => b.saving - a.saving)[0];

  if (bestOrderPromotion && bestOrderPromotion.saving > 0) {

    orderDiscount = bestOrderPromotion.saving;

    appliedPromotions.push(
      `${bestOrderPromotion.promo.name} (save RM ${roundMoney(orderDiscount).toFixed(2)})`
    );
  }

  const discountTotal = roundMoney(
    bundleDiscount + itemDiscount + orderDiscount
  );

  const total = roundMoney(
    Math.max(0, subtotal + safeAddOns - discountTotal)
  );

  return {
    subtotal: roundMoney(subtotal),
    addOns: roundMoney(safeAddOns),
    bundleDiscount: roundMoney(bundleDiscount),
    itemDiscount: roundMoney(itemDiscount),
    orderDiscount: roundMoney(orderDiscount),
    discountTotal,
    total,
    appliedPromotions
  };
}
