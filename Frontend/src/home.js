import {
  loadActivePromotions,
  syncBackendPromotions
} from './discount-utils.js';

import './logout.js';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';
const PROMO_KEY = 'smartbiteActivePromotions';

const container = document.getElementById('homepage-promotions');
const promotionSummary = document.getElementById('homepage-promotion-summary');

function findFood(foodId, foods) {
  return foods.find(item => {
    const backendId = String(item.foodId || '');
    const targetId = String(foodId);

    return (
      backendId === targetId ||
      Number(backendId.replace(/^F/i, '')) ===
        Number(targetId.replace(/^F/i, ''))
    );
  });
}

function isFoodAvailable(food) {
  return Boolean(
    food &&
    food.available === true &&
    food.manualAvailable === true &&
    food.stockAvailable === true
  );
}

function getPromotionAvailability(promo, foods) {
  if (promo.type === 'item' && String(promo.itemId).toUpperCase() === 'ALL') {
    const available = foods.some(isFoodAvailable);
    return { available, message: available ? '' : 'No foods are currently available.' };
  }

  const foodIds = promo.type === 'bundle'
    ? (Array.isArray(promo.itemIds) ? promo.itemIds : [])
    : promo.type === 'item' ? [promo.itemId] : [];

  if (promo.type === 'bundle' && foodIds.length < 2) {
    return { available: false, message: 'The bundle details need updating. Please check back later.' };
  }

  const unavailable = foodIds.map(id => findFood(id, foods)).filter(food => !isFoodAvailable(food));
  if (unavailable.some(food => !food)) {
    return { available: false, message: 'An item in this offer is no longer on the menu.' };
  }
  return {
    available: unavailable.length === 0,
    message: unavailable.length
      ? `${unavailable.map(food => food.name).join(' + ')} currently unavailable. This offer can be used when the food is available again.`
      : ''
  };
}

function escapeHTML(value) {
  return String(value ?? '').replace(/[&<>"']/g, character => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
  })[character]);
}

function getPromotionCategory(type) {
  const categories = {
    item: 'Food Discount',
    bundle: 'Bundle Deal',
    order: 'Order Discount'
  };

  return categories[type] || 'Special Promotion';
}

async function renderPromotions() {
  if (!container) return;

  try {
    const response = await fetch(
      `${API_BASE_URL}/foods`,
      { cache: 'no-store' }
    );

    if (!response.ok) {
      throw new Error('Unable to load food availability.');
    }

    const foods = await response.json();

    if (!Array.isArray(foods)) {
      throw new Error('Invalid food response from backend.');
    }

    await syncBackendPromotions();

    const promotions = loadActivePromotions();

    // Activation controls visibility; food availability controls the offer status.
    const offers = promotions.map(promo => ({ promo, ...getPromotionAvailability(promo, foods) }));
    const availableCount = offers.filter(offer => offer.available).length;
    const unavailableCount = offers.length - availableCount;
    if (promotionSummary) {
      promotionSummary.textContent = offers.length
        ? `${offers.length} active voucher${offers.length === 1 ? '' : 's'} · ${availableCount} available now` +
          (unavailableCount ? ` · ${unavailableCount} temporarily unavailable` : '')
        : '';
    }

    if (offers.length === 0) {
      container.innerHTML = `
        <p class="no-promotions">
          No active promotions at the moment. Check back soon!
        </p>
      `;
      return;
    }

    container.innerHTML = offers.map(({ promo, available, message }) => {
      let description = '';

      if (promo.type === 'bundle') {
        const foodNames = promo.itemIds?.map(id => findFood(id, foods)?.name).filter(Boolean).join(' + ');
        description = `Special bundle price: RM ${Number(
          promo.bundlePrice
        ).toFixed(2)}${foodNames ? ` · ${foodNames}` : ''}`;
      } else if (promo.type === 'item') {
        const foodName = String(promo.itemId).toUpperCase() === 'ALL'
          ? 'all foods'
          : findFood(promo.itemId, foods)?.name || 'selected food';
        description = `${promo.percent}% OFF on ${foodName}`;
      } else if (promo.type === 'order') {
        description = `${promo.percent}% OFF your order`;

        if (Number(promo.minSpend) > 0) {
          description += ` · Min. spend RM ${Number(
            promo.minSpend
          ).toFixed(2)}`;
        }
      }

      const destination = promo.type === 'item'
        ? `food-menu.html?item=${encodeURIComponent(promo.itemId)}`
        : promo.type === 'bundle' && promo.itemIds?.length
          ? `food-menu.html?items=${encodeURIComponent(promo.itemIds.join(','))}`
          : 'food-menu.html';

      return `
        <div class="promotion-card${available ? '' : ' promotion-card-unavailable'}"
          data-promotion-id="${escapeHTML(promo.id)}" data-promotion-available="${available}">

          <span class="promotion-category-label">
            ${getPromotionCategory(promo.type)}
          </span>

          <span class="promotion-badge">
            ${available ? 'SPECIAL OFFER' : 'TEMPORARILY UNAVAILABLE'}
          </span>

          <h3>${escapeHTML(promo.name)}</h3>

          <p>${escapeHTML(description)}</p>
          ${message ? `<p class="promotion-availability">${escapeHTML(message)}</p>` : ''}

          <a
            href="${destination}"
            class="promotion-button"
          >
            ${available ? 'Order Now →' : 'View Foods →'}
          </a>

        </div>
      `;
    }).join('');

  } catch (error) {
    console.error('Unable to load homepage promotions:', error);
    if (promotionSummary) promotionSummary.textContent = '';

    container.innerHTML = `
      <p class="no-promotions">
        Unable to load promotions. Please try again later.
      </p>
    `;
  }
}

window.addEventListener('storage', event => {
  if (event.key === PROMO_KEY) {
    renderPromotions();
  }
});

// Refresh when returning to the homepage
document.addEventListener('visibilitychange', () => {
  if (!document.hidden) {
    renderPromotions();
  }
});

// Refresh when the browser window receives focus
window.addEventListener('focus', renderPromotions);

// Update when promotions change in the same tab
window.addEventListener('smartbite:promotions-updated', renderPromotions);
// Load promotions when homepage first opens
renderPromotions();
