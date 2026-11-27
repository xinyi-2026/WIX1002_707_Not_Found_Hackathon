import { loadActivePromotions } from './discount-utils.js';
const INVENTORY_KEY = 'smartbiteIngredients';
const PROMO_KEY = 'smartbiteActivePromotions';

const container = document.getElementById('homepage-promotions');

const foodIngredientRequirements = {
  1: [1, 3],
  2: [1, 2],
  3: [1, 3],
  4: [1, 2],
  5: [3, 4],
  6: [4],
  7: [4],
  8: [2, 4],
  9: [5],
  10: [5],
  11: [2],
  12: [],
  13: [6],
  14: [7],
  15: [7],
  16: [8]
};

function loadInventory() {
  try {
    const inventory = JSON.parse(
      localStorage.getItem(INVENTORY_KEY) || '[]'
    );

    return Array.isArray(inventory) ? inventory : [];
  } catch (error) {
    console.error('Unable to load inventory:', error);
    return [];
  }
}

function isFoodAvailable(foodId, inventory) {
  const required = foodIngredientRequirements[foodId] || [];

  return required.every(ingredientId => {
    const ingredient = inventory.find(
      item => Number(item.id) === Number(ingredientId)
    );

    return ingredient && Number(ingredient.quantity) > 0;
  });
}

function getPromotionCategory(type) {
  const categories = {
    item: 'Food Discount',
    bundle: 'Bundle Deal',
    order: 'Order Discount'
  };

  return categories[type] || 'Special Promotion';
}

function renderPromotions() {
  if (!container) return;

  const promotions = loadActivePromotions();
  const inventory = loadInventory();

  const availablePromotions = promotions.filter(promo => {
    if (promo.type === 'item') {
      return isFoodAvailable(promo.itemId, inventory);
    }

    if (promo.type === 'bundle') {
      return Array.isArray(promo.itemIds) &&
        promo.itemIds.every(id => isFoodAvailable(id, inventory));
    }

    return true;
  });

  if (availablePromotions.length === 0) {
    container.innerHTML = `
      <p class="no-promotions">
        No active promotions at the moment. Check back soon!
      </p>
    `;
    return;
  }

  container.innerHTML = availablePromotions.map(promo => {
    let description = '';

    if (promo.type === 'bundle') {
      description = `Special bundle price: RM ${Number(
        promo.bundlePrice
      ).toFixed(2)}`;
    } else if (promo.type === 'item') {
      description = `${promo.percent}% OFF on selected food`;
    } else if (promo.type === 'order') {
      description = `${promo.percent}% OFF your order`;

      if (Number(promo.minSpend) > 0) {
        description += ` · Min. spend RM ${Number(
          promo.minSpend
        ).toFixed(2)}`;
      }
    }

    const destination = promo.type === 'item'
      ? `food-menu.html?item=${promo.itemId}`
      : promo.type === 'bundle'
        ? `food-menu.html?items=${promo.itemIds.join(',')}`
        : 'food-menu.html';

    return `
      <div class="promotion-card">

        <span class="promotion-category-label">
          ${getPromotionCategory(promo.type)}
        </span>

        <span class="promotion-badge">
          SPECIAL OFFER
        </span>

        <h3>${promo.name}</h3>

        <p>${description}</p>

        <a
          href="${destination}"
          class="promotion-button"
        >
          Order Now →
        </a>

      </div>
    `;
  }).join('');
}

renderPromotions();

// Update when promotions or inventory change in another tab
window.addEventListener('storage', event => {
  if (
    event.key === PROMO_KEY ||
    event.key === INVENTORY_KEY
  ) {
    renderPromotions();
  }
});

// Update when promotions change in the same tab
window.addEventListener('smartbite:promotions-updated', renderPromotions);
