import {
  loadActivePromotions,
  syncBackendPromotions
} from './discount-utils.js';

import './logout.js';

const API_BASE_URL = 'http://localhost:8080/api';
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

function isFoodAvailable(foodId, foods) {
  const food = foods.find(item => {
    const backendId = String(item.foodId || '');
    const targetId = String(foodId);

    return (
      backendId === targetId ||
      Number(backendId.replace(/^F/i, '')) ===
        Number(targetId.replace(/^F/i, ''))
    );
  });

  return Boolean(
    food &&
    food.available === true &&
    food.manualAvailable === true &&
    food.stockAvailable === true
  );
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

    const availablePromotions = promotions.filter(promo => {
      if (promo.type === 'item') {
        return isFoodAvailable(promo.itemId, foods);
      }

      if (promo.type === 'bundle') {
        return Array.isArray(promo.itemIds) &&
          promo.itemIds.every(id =>
            isFoodAvailable(id, foods)
          );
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

  } catch (error) {
    console.error('Unable to load homepage promotions:', error);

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