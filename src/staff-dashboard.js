const dateElement = document.getElementById('current-date');

if (dateElement) {
  dateElement.textContent = new Date().toLocaleDateString('en-MY', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
    year: 'numeric'
  });
}


/* =========================
   Dynamic Sales Dashboard
========================= */

const SB_ORDERS_KEY = 'smartbiteOrders';

function sbLoadOrders() {
  try {
    const orders = JSON.parse(
      localStorage.getItem(SB_ORDERS_KEY) || '[]'
    );

    return Array.isArray(orders)
      ? orders.filter(order => order.status !== 'Cancelled')
      : [];
  } catch (error) {
    console.error('Unable to load sales orders:', error);
    return [];
  }
}

function sbGetOrderDate(order) {
  const value = order.createdAt || order.confirmedAt;
  if (!value) return null;

  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? null : date;
}

function sbDateKey(date) {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');

  return `${year}-${month}-${day}`;
}

function sbStartOfDay(date) {
  return new Date(
    date.getFullYear(),
    date.getMonth(),
    date.getDate()
  );
}

function sbGetPeriodRange(period, offset = 0) {
  const today = sbStartOfDay(new Date());

  if (period === 'today') {
    const start = new Date(today);
    start.setDate(start.getDate() - offset);

    const end = new Date(start);
    end.setDate(end.getDate() + 1);

    return { start, end };
  }

  if (period === 'week') {
    const start = new Date(today);
    const day = (start.getDay() + 6) % 7;

    start.setDate(start.getDate() - day - offset * 7);

    const end = new Date(start);
    end.setDate(end.getDate() + 7);

    return { start, end };
  }

  const start = new Date(
    today.getFullYear(),
    today.getMonth() - offset,
    1
  );

  const end = new Date(
    start.getFullYear(),
    start.getMonth() + 1,
    1
  );

  return { start, end };
}

function sbIsWithinRange(order, range) {
  const date = sbGetOrderDate(order);

  return date &&
    date >= range.start &&
    date < range.end;
}

function sbGetOrderRevenue(order) {
  return Math.max(0, Number(order.total) || 0);
}

function sbGetItemDetails(order) {
  const items = Array.isArray(order.items) ? order.items : [];

  return items.map(item => {
    const quantity = Math.max(0, Number(item.quantity) || 0);
    const price = Math.max(0, Number(item.price) || 0);

    return {
      id: Number(item.id),
      name: item.name || `Food #${item.id || '?'}`,
      category: item.category || 'Others',
      quantity,
      subtotal: price * quantity
    };
  }).filter(item => item.quantity > 0);
}

// Allocate order discounts proportionally to each item.
function sbGetAllocatedItems(order) {
  const items = sbGetItemDetails(order);
  const subtotal = items.reduce(
    (sum, item) => sum + item.subtotal,
    0
  );

  const orderRevenue = sbGetOrderRevenue(order);

  if (!subtotal) return items.map(item => ({
    ...item,
    revenue: 0
  }));

  return items.map(item => ({
    ...item,
    revenue: orderRevenue * item.subtotal / subtotal
  }));
}

function sbFormatRM(value) {
  return `RM ${Number(value || 0).toLocaleString('en-MY', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })}`;
}

function sbGetSalesSummary(orders) {
  const revenue = orders.reduce(
    (sum, order) => sum + sbGetOrderRevenue(order),
    0
  );

  return {
    revenue,
    count: orders.length,
    average: orders.length ? revenue / orders.length : 0
  };
}

/* Sales Overview */

const salesPeriodSelect = document.getElementById('sales-period');

function renderSalesOverview() {
  const period = salesPeriodSelect?.value || 'today';

  const currentRange = sbGetPeriodRange(period, 0);
  const previousRange = sbGetPeriodRange(period, 1);

  const orders = sbLoadOrders();

  const currentOrders = orders.filter(order =>
    sbIsWithinRange(order, currentRange)
  );

  const previousOrders = orders.filter(order =>
    sbIsWithinRange(order, previousRange)
  );

  const current = sbGetSalesSummary(currentOrders);
  const previous = sbGetSalesSummary(previousOrders);

  const salesElement = document.getElementById('total-sales');
  const ordersElement = document.getElementById('total-orders');
  const averageElement = document.getElementById('average-order');

  if (salesElement) salesElement.textContent = sbFormatRM(current.revenue);
  if (ordersElement) ordersElement.textContent = current.count;
  if (averageElement) averageElement.textContent = sbFormatRM(current.average);

  const growthElements = document.querySelectorAll(
    '.stats-grid .stat-growth'
  );

  const metrics = [
    { current: current.revenue, previous: previous.revenue, suffix: ' sales' },
    { current: current.count, previous: previous.count, suffix: ' orders' }
  ];

  growthElements.forEach((element, index) => {
    const metric = metrics[index];
    if (!metric) return;

    const difference = metric.current - metric.previous;
    const percentage = metric.previous > 0
      ? (difference / metric.previous) * 100
      : null;

    element.classList.toggle('positive', difference >= 0);
    element.classList.toggle('negative', difference < 0);

    const changeText = percentage === null
      ? (metric.current > 0 ? 'New activity' : 'No previous data')
      : `${difference >= 0 ? '↑' : '↓'} ${Math.abs(percentage).toFixed(1)}%`;

    element.textContent = `${changeText} from previous period`;
  });
}

salesPeriodSelect?.addEventListener('change', renderSalesOverview);

/* Weekly Sales Chart */

let sbWeeklyChart = null;
let sbDonutChart = null;

function sbGetLastSevenDays() {
  const today = sbStartOfDay(new Date());

  return Array.from({ length: 7 }, (_, index) => {
    const date = new Date(today);
    date.setDate(today.getDate() - 6 + index);

    return date;
  });
}

function sbGetCategorySales(orders) {
  const totals = {};

  orders.forEach(order => {
    sbGetAllocatedItems(order).forEach(item => {
      const category = item.category || 'Others';
      totals[category] = (totals[category] || 0) + item.revenue;
    });
  });

  return Object.entries(totals)
    .map(([name, revenue]) => ({ name, revenue }))
    .sort((a, b) => b.revenue - a.revenue);
}

function renderWeeklySalesChart() {
  const canvas = document.getElementById('weekly-sales-chart');
  const donutCanvas = document.getElementById('sales-donut-chart');

  if (!window.Chart || !canvas || !donutCanvas) return;

  const orders = sbLoadOrders();
  const dates = sbGetLastSevenDays();

  const dailySales = dates.map(date => {
    const key = sbDateKey(date);

    const revenue = orders
      .filter(order => {
        const orderDate = sbGetOrderDate(order);
        return orderDate && sbDateKey(orderDate) === key;
      })
      .reduce((sum, order) => sum + sbGetOrderRevenue(order), 0);

    return {
      date,
      label: date.toLocaleDateString('en-MY', {
        weekday: 'short'
      }),
      revenue
    };
  });

  const categories = sbGetCategorySales(
    orders.filter(order => {
      const date = sbGetOrderDate(order);
      return date && date >= dates[0] &&
        date < new Date(dates[6].getFullYear(),
          dates[6].getMonth(), dates[6].getDate() + 1);
    })
  );

  const selectedDay = document.getElementById('selected-day');
  const selectedRevenue = document.getElementById('selected-revenue');

  function showSelectedDay(index) {
    const item = dailySales[index];
    if (!item) return;

    if (selectedDay) {
      selectedDay.textContent = item.date.toLocaleDateString('en-MY', {
        weekday: 'long',
        day: 'numeric',
        month: 'short'
      });
    }

    if (selectedRevenue) {
      selectedRevenue.textContent = sbFormatRM(item.revenue);
    }
  }

  if (sbWeeklyChart) {
    sbWeeklyChart.data.labels = dailySales.map(item => item.label);
    sbWeeklyChart.data.datasets[0].data =
      dailySales.map(item => item.revenue);
    sbWeeklyChart.update();
  } else {
    sbWeeklyChart = new Chart(canvas, {
      type: 'line',
      data: {
        labels: dailySales.map(item => item.label),
        datasets: [{
          label: 'Revenue',
          data: dailySales.map(item => item.revenue),
          borderColor: '#E98945',
          backgroundColor: 'rgba(233, 137, 69, 0.12)',
          fill: true,
          tension: 0.4,
          borderWidth: 3,
          pointRadius: 5,
          pointHoverRadius: 8,
          pointBackgroundColor: '#E98945',
          pointBorderColor: '#FFFFFF',
          pointBorderWidth: 2
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: {
          legend: { display: false },
          tooltip: {
            callbacks: {
              label: context => ` ${sbFormatRM(context.parsed.y)}`
            }
          }
        },
        scales: {
          y: {
            beginAtZero: true,
            grid: { color: '#F1ECE6' },
            ticks: {
              callback: value => `RM ${value}`
            }
          },
          x: {
            grid: { display: false }
          }
        },
        onClick: (event, elements) => {
          if (elements.length) {
            showSelectedDay(elements[0].index);
          }
        }
      }
    });
  }

  showSelectedDay(6);

  const categoryLabels = categories.map(item => item.name);
  const categoryValues = categories.map(item => item.revenue);
  const totalCategoryRevenue = categoryValues.reduce(
    (sum, value) => sum + value,
    0
  );

  const categoryColors = [
    '#E98945', '#F3B77F', '#E7C6A8',
    '#A9B8A0', '#C6A6A0', '#B9B5D8'
  ];

  function showSelectedCategory(index) {
    const item = categories[index];
    if (!item) return;

    const nameElement = document.getElementById('selected-category');
    const shareElement = document.getElementById('selected-category-share');

    if (nameElement) nameElement.textContent = item.name;

    if (shareElement) {
      const share = totalCategoryRevenue
        ? item.revenue / totalCategoryRevenue * 100
        : 0;

      shareElement.textContent = `${share.toFixed(1)}%`;
    }
  }

  if (sbDonutChart) {
    sbDonutChart.data.labels = categoryLabels;
    sbDonutChart.data.datasets[0].data = categoryValues;
    sbDonutChart.update();
  } else {
    sbDonutChart = new Chart(donutCanvas, {
      type: 'doughnut',
      data: {
        labels: categoryLabels,
        datasets: [{
          data: categoryValues,
          backgroundColor: categoryLabels.map(
            (_, index) => categoryColors[index % categoryColors.length]
          ),
          borderWidth: 3,
          borderColor: '#FFFFFF',
          hoverOffset: 10
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        cutout: '68%',
        plugins: {
          legend: {
            position: 'bottom',
            labels: {
              usePointStyle: true,
              padding: 16,
              font: { family: 'Poppins', size: 10 }
            }
          },
          tooltip: {
            callbacks: {
              label: context => {
                const amount = context.parsed;
                const share = totalCategoryRevenue
                  ? amount / totalCategoryRevenue * 100
                  : 0;

                return ` ${sbFormatRM(amount)} (${share.toFixed(1)}%)`;
              }
            }
          }
        },
        onClick: (event, elements) => {
          if (elements.length) {
            showSelectedCategory(elements[0].index);
          }
        }
      }
    });
  }

  if (categories.length) {
    showSelectedCategory(0);
  } else {
    document.getElementById('selected-category').textContent = 'No sales yet';
    document.getElementById('selected-category-share').textContent = '0%';
  }
}

/* Popular Foods */

const popularFoodGrid = document.getElementById('popular-food-grid');

const sbFoodImages = {
  1: ['expanded', '0% 0%'],
  2: ['classic', '0% 0%'],
  3: ['classic', '50% 0%'],
  4: ['expanded', '33.333% 0%'],
  5: ['expanded', '66.666% 0%'],
  6: ['expanded', '100% 0%'],
  7: ['classic', '100% 0%'],
  8: ['expanded', '0% 50%'],
  9: ['expanded', '33.333% 50%'],
  10: ['expanded', '66.666% 50%'],
  11: ['expanded', '100% 50%'],
  12: ['classic', '0% 100%'],
  13: ['expanded', '0% 100%'],
  14: ['classic', '50% 100%'],
  15: ['classic', '100% 100%'],
  16: ['expanded', '33.333% 100%']
};

function renderPopularFoods() {
  if (!popularFoodGrid) return;

  const orders = sbLoadOrders().filter(order => {
    const date = sbGetOrderDate(order);
    const range = sbGetPeriodRange('week');
    return date && date >= range.start && date < range.end;
  });

  const foods = {};

  orders.forEach(order => {
    sbGetAllocatedItems(order).forEach(item => {
      if (!foods[item.id]) {
        foods[item.id] = {
          ...item,
          sold: 0,
          revenue: 0
        };
      }

      foods[item.id].sold += item.quantity;
      foods[item.id].revenue += item.revenue;
    });
  });

  const topFoods = Object.values(foods)
    .sort((a, b) => b.sold - a.sold)
    .slice(0, 3);

  if (!topFoods.length) {
    popularFoodGrid.innerHTML =
      '<p>No food sales recorded this week yet.</p>';
    return;
  }

  popularFoodGrid.innerHTML = topFoods.map((food, index) => {
    const image = sbFoodImages[food.id] || ['expanded', '0% 0%'];

    return `
      <div class="food-performance-card">
        <div class="food-rank">
          ${index === 0 ? '#1 BEST SELLER' : `#${index + 1}`}
        </div>

        <div
          class="food-performance-image food-image--${image[0]}"
          style="background-position: ${image[1]};"
        ></div>

        <div class="food-performance-info">
          <h3>${food.name}</h3>
          <span class="food-category">${food.category}</span>

          <div class="food-performance-stats">
            <div>
              <span>Sold</span>
              <strong>${food.sold}</strong>
            </div>
            <div>
              <span>Revenue</span>
              <strong>${sbFormatRM(food.revenue)}</strong>
            </div>
          </div>
        </div>
      </div>
    `;
  }).join('');
}

/* Refresh Dashboard */

function renderSalesDashboard() {
  renderSalesOverview();
  renderWeeklySalesChart();
  renderPopularFoods();
}

renderSalesDashboard();

window.addEventListener('storage', event => {
  if (event.key === SB_ORDERS_KEY) {
    renderSalesDashboard();
  }
});

window.addEventListener('smartbite:orders-updated', () => {
  renderSalesDashboard();
});

// Sidebar navigation active state

// Sidebar page switching
const sidebarLinks = document.querySelectorAll('.sidebar-link[href^="#"]');
const dashboardViews = document.querySelectorAll('.dashboard-view');

const pageMap = {
  '#sales-overview': {
    viewId: 'dashboard-view',
    title: 'Dashboard',
    description: "Here's how your stall is performing today."
  },
  '#orders': {
    viewId: 'orders-view',
    title: 'Orders Management',
    description: "View and manage your customers' orders."
  },
    '#menu-management': {
    viewId: 'menu-view',
    title: 'Menu Management',
    description: 'Manage your food items, prices and availability.'
  },
  '#ai-insights': {
    viewId: 'ai-view',
    title: 'AI Insights',
    description: 'Smart recommendations to grow your stall sales.'
  }
};

const pageTitle = document.querySelector('.dashboard-header h1');
const pageDescription = document.querySelector('.dashboard-header .header-description');

sidebarLinks.forEach((link) => {
  link.addEventListener('click', (event) => {
    const page = pageMap[link.getAttribute('href')];

    // Skip pages that have not been created yet
    if (!page) return;

    event.preventDefault();

    // Hide all views
dashboardViews.forEach((view) => {
  view.classList.remove('active');
  view.style.display = 'none';
});

// Show the selected view
const selectedView = document.getElementById(page.viewId);

if (selectedView) {
  selectedView.classList.add('active');
  selectedView.style.display = 'block';
}

// Return to the top after switching pages
window.scrollTo({
  top: 0,
  behavior: 'smooth'
});

    // Update Sidebar highlight
    sidebarLinks.forEach((item) => {
      item.classList.remove('active');
    });

    link.classList.add('active');

    // Update page heading
    if (pageTitle) pageTitle.textContent = page.title;
    if (pageDescription) pageDescription.textContent = page.description;
  });
});

/* =========================
   Menu Management Tabs
========================= */

const menuTabs = document.querySelectorAll('.menu-tab');
const menuPanels = document.querySelectorAll('.menu-tab-panel');

menuTabs.forEach((tab) => {
  tab.addEventListener('click', () => {
    const targetId = `${tab.dataset.tab}-panel`;
    const targetPanel = document.getElementById(targetId);

    if (!targetPanel) return;

    // Update active tab
    menuTabs.forEach((item) => {
      item.classList.remove('active');
    });

    tab.classList.add('active');

    // Switch content panels
    menuPanels.forEach((panel) => {
      panel.classList.remove('active');
      panel.hidden = true;
    });

    targetPanel.classList.add('active');
    targetPanel.hidden = false;
  });
});

/* =========================
   Vendor Menu Items
========================= */


/* =========================
   Vendor Menu Items
========================= */

const vendorMenuItems = [
  { id: 1, name: 'Nasi Lemak', description: 'Coconut rice with sambal, egg, anchovies and crunchy peanuts.', price: 7.5, category: 'Rice', sheet: 'expanded', position: '0% 0%', available: true },
  { id: 2, name: 'Chicken Rice', description: 'Tender roasted chicken, fragrant rice and crisp cucumber.', price: 8.9, category: 'Rice', sheet: 'classic', position: '0% 0%', available: true },
  { id: 3, name: 'Nasi Goreng', description: 'Smoky fried rice with egg, vegetables and a touch of sambal.', price: 8.5, category: 'Rice', sheet: 'classic', position: '50% 0%', available: true },
  { id: 4, name: 'Nasi Ayam Penyet', description: 'Crispy smashed chicken with steamed rice and fiery sambal.', price: 10.9, category: 'Rice', sheet: 'expanded', position: '33.333% 0%', available: true },
  { id: 5, name: 'Mee Goreng', description: 'Wok-fried yellow noodles with tofu, egg and vegetables.', price: 8.0, category: 'Noodles', sheet: 'expanded', position: '66.666% 0%', available: true },
  { id: 6, name: 'Char Kuey Teow', description: 'Smoky flat rice noodles with prawns, egg and bean sprouts.', price: 9.5, category: 'Noodles', sheet: 'expanded', position: '100% 0%', available: true },
  { id: 7, name: 'Curry Mee', description: 'Rich coconut curry broth with noodles, tofu and fresh herbs.', price: 9.9, category: 'Noodles', sheet: 'classic', position: '100% 0%', available: true },
  { id: 8, name: 'Chicken Noodle Soup', description: 'Clear comforting broth with chicken, noodles and spring onion.', price: 8.9, category: 'Noodles', sheet: 'expanded', position: '0% 50%', available: true },
  { id: 9, name: 'Curry Puff', description: 'Flaky golden pastry filled with fragrant potato curry.', price: 2.5, category: 'Snacks', sheet: 'expanded', position: '33.333% 50%', available: true },
  { id: 10, name: 'French Fries', description: 'Crispy golden fries seasoned lightly and served hot.', price: 4.5, category: 'Snacks', sheet: 'expanded', position: '66.666% 50%', available: true },
  { id: 11, name: 'Chicken Nuggets', description: 'Crunchy bite-sized chicken pieces with chilli dipping sauce.', price: 6.5, category: 'Snacks', sheet: 'expanded', position: '100% 50%', available: true },
  { id: 12, name: 'Spring Rolls', description: 'Golden vegetable rolls served with sweet chilli dip.', price: 5.5, category: 'Snacks', sheet: 'classic', position: '0% 100%', available: true },
  { id: 13, name: 'Iced Milo', description: 'Chilled chocolate malt drink poured over plenty of ice.', price: 3.5, category: 'Drinks', sheet: 'expanded', position: '0% 100%', available: true },
  { id: 14, name: 'Teh Tarik', description: 'Creamy pulled milk tea with a light frothy top.', price: 3.0, category: 'Drinks', sheet: 'classic', position: '50% 100%', available: true },
  { id: 15, name: 'Lemon Tea', description: 'Refreshing black tea with bright lemon and plenty of ice.', price: 3.5, category: 'Drinks', sheet: 'classic', position: '100% 100%', available: true },
  { id: 16, name: 'Orange Juice', description: 'Fresh and vibrant orange juice served perfectly chilled.', price: 4.5, category: 'Drinks', sheet: 'expanded', position: '33.333% 100%', available: true }
];

/* Display Food Items */

const foodItemsList = document.getElementById('food-items-list');

if (foodItemsList) {
  foodItemsList.innerHTML = vendorMenuItems.map((item) => `
    <article class="vendor-food-card" data-food-id="${item.id}">

      <div
        class="vendor-food-image food-image--${item.sheet}"
        style="background-position: ${item.position};"
        role="img"
        aria-label="${item.name}"
      ></div>

      <div class="vendor-food-info">

        <div class="vendor-food-top">
          <span class="vendor-food-category">${item.category}</span>
          <span class="menu-availability ${item.available ? 'available' : 'unavailable'}">
            ${item.available ? 'Available' : 'Unavailable'}
          </span>
        </div>

        <h3>${item.name}</h3>

        <p>${item.description}</p>

        <div class="vendor-food-footer">
          <strong>RM ${item.price.toFixed(2)}</strong>
          <span>Food ID: #${item.id}</span>
        </div>

      </div>
    </article>
  `).join('');
}

/* =========================
   Vendor Ingredient Inventory
========================= */

const vendorIngredients = [
  {
    id: 1,
    name: 'Rice',
    quantity: 20,
    unit: 'kg',
    reorderLevel: 5,
    usedIn: 'Nasi Lemak, Chicken Rice, Nasi Goreng'
  },
  {
    id: 2,
    name: 'Chicken',
    quantity: 0,
    unit: 'kg',
    reorderLevel: 3,
    usedIn: 'Chicken Rice, Nasi Ayam Penyet, Chicken Noodle Soup'
  },
  {
    id: 3,
    name: 'Eggs',
    quantity: 5,
    unit: 'trays',
    reorderLevel: 2,
    usedIn: 'Nasi Lemak, Nasi Goreng, Mee Goreng'
  },
  {
    id: 4,
    name: 'Yellow Noodles',
    quantity: 12,
    unit: 'kg',
    reorderLevel: 3,
    usedIn: 'Mee Goreng, Char Kuey Teow, Curry Mee'
  },
  {
    id: 5,
    name: 'Potatoes',
    quantity: 1,
    unit: 'kg',
    reorderLevel: 2,
    usedIn: 'Curry Puff'
  },
  {
    id: 6,
    name: 'Milo Powder',
    quantity: 6,
    unit: 'kg',
    reorderLevel: 2,
    usedIn: 'Iced Milo'
  },
  {
    id: 7,
    name: 'Tea Leaves',
    quantity: 4,
    unit: 'kg',
    reorderLevel: 1,
    usedIn: 'Teh Tarik, Lemon Tea'
  },
  {
    id: 8,
    name: 'Oranges',
    quantity: 0,
    unit: 'kg',
    reorderLevel: 2,
    usedIn: 'Orange Juice'
  }
];

/* Shared Ingredient Inventory */

const INVENTORY_STORAGE_KEY = 'smartbiteIngredients';

function restoreIngredientStock() {
  try {
    const savedIngredients = JSON.parse(
      localStorage.getItem(INVENTORY_STORAGE_KEY) || '[]'
    );

    if (!Array.isArray(savedIngredients)) return;

    savedIngredients.forEach((saved) => {
      const ingredient = vendorIngredients.find(
        (item) => item.id === saved.id
      );

      if (
        ingredient &&
        Number.isFinite(saved.quantity) &&
        saved.quantity >= 0
      ) {
        ingredient.quantity = saved.quantity;
      }
    });

  } catch (error) {
    console.error('Unable to restore ingredient stock:', error);
  }
}

restoreIngredientStock();

/* Food Ingredient Requirements */

const foodIngredientRequirements = {
  1: [1, 3],       // Nasi Lemak: Rice, Eggs
  2: [1, 2],       // Chicken Rice: Rice, Chicken
  3: [1, 3],       // Nasi Goreng: Rice, Eggs
  4: [1, 2],       // Nasi Ayam Penyet: Rice, Chicken
  5: [3, 4],       // Mee Goreng: Eggs, Yellow Noodles
  6: [4],          // Char Kuey Teow: Yellow Noodles
  7: [4],          // Curry Mee: Yellow Noodles
  8: [2, 4],       // Chicken Noodle Soup: Chicken, Noodles
  9: [5],          // Curry Puff: Potatoes
  10: [5],         // French Fries: Potatoes
  11: [2],         // Chicken Nuggets: Chicken
  12: [],           // Spring Rolls: Not tracked yet
  13: [6],         // Iced Milo: Milo Powder
  14: [7],         // Teh Tarik: Tea Leaves
  15: [7],         // Lemon Tea: Tea Leaves
  16: [8]          // Orange Juice: Oranges
};


/* Automatically Update Food Availability */

function updateFoodAvailability() {
  vendorMenuItems.forEach((item) => {

    const requiredIngredients =
      foodIngredientRequirements[item.id] || [];

    // Check whether all required ingredients are in stock
    const isAvailable = requiredIngredients.every((ingredientId) => {
      const ingredient = vendorIngredients.find(
        (item) => item.id === ingredientId
      );

      return ingredient && ingredient.quantity > 0;
    });

    item.available = isAvailable;

    // Find the matching food card
    const foodCard = document.querySelector(
      `.vendor-food-card[data-food-id="${item.id}"]`
    );

    if (!foodCard) return;

    // Update the availability label
    const statusBadge = foodCard.querySelector('.menu-availability');

    if (!statusBadge) return;

    statusBadge.textContent = isAvailable
      ? 'Available'
      : 'Unavailable';

    statusBadge.className = `menu-availability ${
      isAvailable ? 'available' : 'unavailable'
    }`;
  });
}

// Check food availability when the page loads
updateFoodAvailability();
/* Display Ingredient Inventory */

const inventoryList = document.getElementById('inventory-list');

function getInventoryStatus(ingredient) {
  if (ingredient.quantity <= 0) {
    return {
      label: 'Out of Stock',
      className: 'out-of-stock'
    };
  }

  if (ingredient.quantity <= ingredient.reorderLevel) {
    return {
      label: 'Low Stock',
      className: 'low-stock'
    };
  }

  return {
    label: 'In Stock',
    className: 'in-stock'
  };
}

if (inventoryList) {
  inventoryList.innerHTML = `
    <div class="inventory-table-wrapper">
      <table class="inventory-table">
        <thead>
          <tr>
            <th>Ingredient</th>
            <th>Available Stock</th>
            <th>Reorder Level</th>
            <th>Used In</th>
            <th>Status</th>
            <th>Action</th>
          </tr>
        </thead>

        <tbody>
          ${vendorIngredients.map((ingredient) => {
            const status = getInventoryStatus(ingredient);

            return `
              <tr>
                <td><strong>${ingredient.name}</strong></td>
                <td>${ingredient.quantity} ${ingredient.unit}</td>
                <td>${ingredient.reorderLevel} ${ingredient.unit}</td>
                <td>${ingredient.usedIn}</td>
                <td>
                  <span class="inventory-status ${status.className}">
                    ${status.label}
                  </span>
                </td>
                <td>
                    <button
                        class="edit-stock-button"
                        type="button"
                        data-ingredient-id="${ingredient.id}"
                    > 
                        Edit Stock
                    </button>
                </td>
              </tr>
            `;
          }).join('')}
        </tbody>
      </table>
    </div>
  `;
}
// Edit Ingredient Stock
if (inventoryList) {
  inventoryList.addEventListener('click', (event) => {
    const button = event.target.closest('.edit-stock-button');

    if (!button) return;

    const ingredientId = Number(button.dataset.ingredientId);

    const ingredient = vendorIngredients.find(
      (item) => item.id === ingredientId
    );

    if (!ingredient) return;

    const input = window.prompt(
      `Enter new stock quantity for ${ingredient.name} (${ingredient.unit}):`,
      ingredient.quantity
    );

    if (input === null) return;

    const newQuantity = Number(input);

    if (input.trim() === '' || !Number.isFinite(newQuantity) || newQuantity < 0) {
      alert('Please enter a valid non-negative quantity.');
      return;
    }

    ingredient.quantity = newQuantity;

  // Save inventory for Student Food Menu
  localStorage.setItem(
    INVENTORY_STORAGE_KEY,
    JSON.stringify(
      vendorIngredients.map((item) => ({
      id: item.id,
      quantity: item.quantity
    }))
  )
);
    const row = button.closest('tr');
    const status = getInventoryStatus(ingredient);

    row.cells[1].textContent =
      `${ingredient.quantity} ${ingredient.unit}`;

    const statusBadge = row.querySelector('.inventory-status');

    statusBadge.textContent = status.label;
    statusBadge.className = `inventory-status ${status.className}`;
    updateFoodAvailability();
  });
}


/* =========================
   Dynamic Daily Sales Report
========================= */

let dailyFoodSales = [];
let dailyHourlySales = [];
let dailyCategorySales = [];

const dailyFoodSalesBody = document.getElementById(
  'daily-food-sales-body'
);

const dailyReportDateInput = document.getElementById(
  'daily-report-date'
);

function getLocalDateString() {
  return sbDateKey(new Date());
}

if (dailyReportDateInput && !dailyReportDateInput.value) {
  dailyReportDateInput.value = getLocalDateString();
}

let dailyHourlyChart = null;
let dailyCategoryChart = null;

function sbGetHourlyLabels() {
  return [
    '9 AM', '10 AM', '11 AM', '12 PM',
    '1 PM', '2 PM', '3 PM', '4 PM'
  ];
}

function sbGetDailySalesData(dateString) {
  const orders = sbLoadOrders().filter(order => {
    const date = sbGetOrderDate(order);
    return date && sbDateKey(date) === dateString;
  });

  const foodMap = {};
  const hourlyMap = {};

  sbGetHourlyLabels().forEach(label => {
    hourlyMap[label] = 0;
  });

  orders.forEach(order => {
    const orderDate = sbGetOrderDate(order);

    if (orderDate) {
      const hour = orderDate.getHours();

      if (hour >= 9 && hour <= 16) {
        const label = sbGetHourlyLabels()[hour - 9];
        hourlyMap[label] += sbGetOrderRevenue(order);
      }
    }

    sbGetAllocatedItems(order).forEach(item => {
      if (!foodMap[item.id]) {
        foodMap[item.id] = {
          id: item.id,
          name: item.name,
          category: item.category,
          sold: 0,
          revenue: 0
        };
      }

      foodMap[item.id].sold += item.quantity;
      foodMap[item.id].revenue += item.revenue;
    });
  });

  const foods = Object.values(foodMap).sort(
    (a, b) => b.revenue - a.revenue
  );

  const hourly = sbGetHourlyLabels().map(hour => ({
    hour,
    revenue: hourlyMap[hour]
  }));

  const categoryTotals = {};

  foods.forEach(food => {
    categoryTotals[food.category] =
      (categoryTotals[food.category] || 0) + food.revenue;
  });

  const categories = ['Rice', 'Noodles', 'Snacks', 'Drinks'];

  Object.keys(categoryTotals).forEach(category => {
    if (!categories.includes(category)) {
      categories.push(category);
    }
  });

  const categorySales = categories.map(name => ({
    name,
    revenue: categoryTotals[name] || 0
  }));

  return {
    foods,
    hourly,
    categories: categorySales
  };
}

function renderDailyFoodSalesTable() {
  if (!dailyFoodSalesBody) return;

  if (!dailyFoodSales.length) {
    dailyFoodSalesBody.innerHTML = `
      <tr>
        <td colspan="4">No sales recorded for this date.</td>
      </tr>
    `;
    return;
  }

  dailyFoodSalesBody.innerHTML = dailyFoodSales.map(food => `
    <tr>
      <td><strong>${food.name}</strong></td>
      <td>${food.category}</td>
      <td>${food.sold}</td>
      <td>${sbFormatRM(food.revenue)}</td>
    </tr>
  `).join('');
}

function renderDailyReportCharts() {
  if (!window.Chart) return;

  const hourlyCanvas = document.getElementById('hourly-sales-chart');
  const categoryCanvas = document.getElementById('category-sales-chart');

  if (!hourlyCanvas || !categoryCanvas) return;

  const dateString =
    dailyReportDateInput?.value || getLocalDateString();

  const report = sbGetDailySalesData(dateString);

  dailyFoodSales = report.foods;
  dailyHourlySales = report.hourly;
  dailyCategorySales = report.categories;

  renderDailyFoodSalesTable();

  const hourlyLabels = dailyHourlySales.map(item => item.hour);
  const hourlyValues = dailyHourlySales.map(item => item.revenue);

  const categoryLabels = dailyCategorySales.map(item => item.name);
  const categoryValues = dailyCategorySales.map(item => item.revenue);

  if (!dailyHourlyChart) {
    dailyHourlyChart = new Chart(hourlyCanvas, {
      type: 'bar',
      data: {
        labels: hourlyLabels,
        datasets: [{
          label: 'Revenue',
          data: hourlyValues,
          backgroundColor: '#E98945',
          borderRadius: 7,
          maxBarThickness: 42
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: {
          legend: { display: false },
          tooltip: {
            callbacks: {
              label: context =>
                ` Revenue: ${sbFormatRM(context.parsed.y)}`
            }
          }
        },
        scales: {
          y: {
            beginAtZero: true,
            ticks: {
              callback: value => `RM ${value}`,
              font: { family: 'Poppins', size: 10 }
            },
            grid: { color: '#F3EEE8' }
          },
          x: {
            ticks: {
              font: { family: 'Poppins', size: 10 }
            },
            grid: { display: false }
          }
        }
      }
    });
  } else {
    dailyHourlyChart.data.labels = hourlyLabels;
    dailyHourlyChart.data.datasets[0].data = hourlyValues;
    dailyHourlyChart.update();
  }

  if (!dailyCategoryChart) {
    dailyCategoryChart = new Chart(categoryCanvas, {
      type: 'doughnut',
      data: {
        labels: categoryLabels,
        datasets: [{
          data: categoryValues,
          backgroundColor: [
            '#E98945',
            '#F3B77F',
            '#E7C6A8',
            '#A9B8A0',
            '#C6A6A0',
            '#B9B5D8'
          ],
          borderWidth: 3,
          borderColor: '#FFFFFF',
          hoverOffset: 10
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        cutout: '65%',
        plugins: {
          legend: {
            position: 'bottom',
            labels: {
              usePointStyle: true,
              padding: 16,
              font: { family: 'Poppins', size: 11 }
            }
          },
          tooltip: {
            callbacks: {
              label: context =>
                ` ${sbFormatRM(context.parsed)}`
            }
          }
        }
      }
    });
  } else {
    dailyCategoryChart.data.labels = categoryLabels;
    dailyCategoryChart.data.datasets[0].data = categoryValues;
    dailyCategoryChart.update();
  }
}

// Update report when the date changes.
dailyReportDateInput?.addEventListener(
  'change',
  renderDailyReportCharts
);

// Create or refresh charts when the report tab is opened.
const dailyReportTab = document.querySelector(
  '.menu-tab[data-tab="sales-report"]'
);

dailyReportTab?.addEventListener('click', () => {
  requestAnimationFrame(renderDailyReportCharts);
});

// Keep report data current if another tab creates an order.
window.addEventListener('storage', event => {
  if (event.key === SB_ORDERS_KEY) {
    renderDailyReportCharts();
  }
});

/* =========================
   Export Daily Sales Report to Excel
========================= */

const exportReportButton = document.getElementById('export-daily-report');

if (exportReportButton) {
  exportReportButton.addEventListener('click', async () => {

    try {
      const reportDate =
        dailyReportDateInput?.value || getLocalDateString();

      const workbook = new ExcelJS.Workbook();

      workbook.creator = 'SmartBite';
      workbook.created = new Date();

      // Shared worksheet styling
      function setupReportSheet(worksheet, title, headers) {
        const columnCount = headers.length;

        // Report title
        worksheet.mergeCells(1, 1, 1, columnCount);

        const titleCell = worksheet.getCell(1, 1);
        titleCell.value = title;
        titleCell.font = {
          name: 'Arial',
          size: 16,
          bold: true,
          color: { argb: 'FFFFFFFF' }
        };
        titleCell.fill = {
          type: 'pattern',
          pattern: 'solid',
          fgColor: { argb: 'FFE98945' }
        };
        titleCell.alignment = {
          horizontal: 'center',
          vertical: 'middle'
        };

        worksheet.getRow(1).height = 32;

        // Report date
        worksheet.mergeCells(2, 1, 2, columnCount);

        const dateCell = worksheet.getCell(2, 1);
        dateCell.value = `Report Date: ${reportDate}`;
        dateCell.font = {
          name: 'Arial',
          size: 11,
          italic: true,
          color: { argb: 'FF8B7D72' }
        };

        // Column headings
        const headerRow = worksheet.getRow(4);
        headerRow.values = headers;
        headerRow.height = 25;

        headerRow.eachCell((cell) => {
          cell.font = {
            name: 'Arial',
            size: 11,
            bold: true,
            color: { argb: 'FFFFFFFF' }
          };

          cell.fill = {
            type: 'pattern',
            pattern: 'solid',
            fgColor: { argb: 'FFE98945' }
          };

          cell.alignment = {
            vertical: 'middle',
            horizontal: 'left'
          };
        });

        worksheet.views = [
          { state: 'frozen', ySplit: 4 }
        ];

        worksheet.autoFilter = {
          from: { row: 4, column: 1 },
          to: { row: 4, column: columnCount }
        };
      }

      // Format table rows
      function formatReportRows(worksheet, startRow, endRow) {
        for (let rowNumber = startRow; rowNumber <= endRow; rowNumber++) {
          const row = worksheet.getRow(rowNumber);

          row.eachCell((cell) => {
            cell.font = {
              name: 'Arial',
              size: 10,
              color: { argb: 'FF38281F' }
            };

            cell.border = {
              bottom: {
                style: 'thin',
                color: { argb: 'FFEEE7DE' }
              }
            };
          });
        }
      }

      // =========================
      // Sheet 1: Hourly Sales
      // =========================

      const hourlySheet = workbook.addWorksheet('Hourly Sales');

      setupReportSheet(
        hourlySheet,
        'SmartBite - Hourly Sales Report',
        ['Time', 'Revenue (RM)']
      );

      dailyHourlySales.forEach((item) => {
        hourlySheet.addRow([
          item.hour,
          item.revenue
        ]);
      });

      const hourlyTotal = dailyHourlySales.reduce(
        (total, item) => total + item.revenue,
        0
      );

      const hourlyTotalRow = hourlySheet.addRow([
        'Total Revenue',
        hourlyTotal
      ]);

      hourlySheet.getColumn(1).width = 24;
      hourlySheet.getColumn(2).width = 22;

      formatReportRows(hourlySheet, 5, hourlySheet.rowCount);

      hourlySheet.getColumn(2).eachCell((cell, rowNumber) => {
        if (rowNumber >= 5) {
          cell.numFmt = '"RM" #,##0.00';
        }
      });

      hourlyTotalRow.font = { bold: true };
      hourlyTotalRow.fill = {
        type: 'pattern',
        pattern: 'solid',
        fgColor: { argb: 'FFFFF0E2' }
      };

      // =========================
      // Sheet 2: Sales by Category
      // =========================

      const categorySheet = workbook.addWorksheet('Sales by Category');

      setupReportSheet(
        categorySheet,
        'SmartBite - Sales by Category',
        ['Category', 'Revenue (RM)']
      );

      dailyCategorySales.forEach((item) => {
        categorySheet.addRow([
          item.name,
          item.revenue
        ]);
      });

      const categoryTotal = dailyCategorySales.reduce(
        (total, item) => total + item.revenue,
        0
      );

      const categoryTotalRow = categorySheet.addRow([
        'Total Revenue',
        categoryTotal
      ]);

      categorySheet.getColumn(1).width = 24;
      categorySheet.getColumn(2).width = 22;

      formatReportRows(categorySheet, 5, categorySheet.rowCount);

      categorySheet.getColumn(2).eachCell((cell, rowNumber) => {
        if (rowNumber >= 5) {
          cell.numFmt = '"RM" #,##0.00';
        }
      });

      categoryTotalRow.font = { bold: true };
      categoryTotalRow.fill = {
        type: 'pattern',
        pattern: 'solid',
        fgColor: { argb: 'FFFFF0E2' }
      };

      // =========================
      // Sheet 3: Food Sales Breakdown
      // =========================

      const foodSheet = workbook.addWorksheet('Food Breakdown');

      setupReportSheet(
        foodSheet,
        'SmartBite - Food Sales Breakdown',
        ['Food Item', 'Category', 'Units Sold', 'Revenue (RM)']
      );

      dailyFoodSales.forEach((food) => {
        foodSheet.addRow([
          food.name,
          food.category,
          food.sold,
          food.revenue
        ]);
      });

      foodSheet.getColumn(1).width = 27;
      foodSheet.getColumn(2).width = 18;
      foodSheet.getColumn(3).width = 16;
      foodSheet.getColumn(4).width = 22;

      formatReportRows(foodSheet, 5, foodSheet.rowCount);

      foodSheet.getColumn(4).eachCell((cell, rowNumber) => {
        if (rowNumber >= 5) {
          cell.numFmt = '"RM" #,##0.00';
        }
      });

      // =========================
      // Download Excel Workbook
      // =========================

      const buffer = await workbook.xlsx.writeBuffer();

      const blob = new Blob(
        [buffer],
        {
          type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
        }
      );

      const url = URL.createObjectURL(blob);
      const link = document.createElement('a');

      link.href = url;
      link.download = `SmartBite-Sales-Report-${reportDate}.xlsx`;

      document.body.appendChild(link);
      link.click();
      link.remove();

      setTimeout(() => URL.revokeObjectURL(url), 1000);

    } catch (error) {
      console.error('Excel export failed:', error);
      alert('Unable to export the Excel report. Please try again.');
    }
  });
}


 
/* =========================
   Pickup Capacity Management
========================= */



/* =========================
   Date-Based Pickup Capacity
========================= */

(() => {
  const STORAGE_KEY = 'smartbitePickupCapacity';

  const table = document.querySelector('.pickup-capacity-table');
  const dateInput = document.getElementById('staff-capacity-date');
  const tableBody = document.getElementById('pickup-capacity-body');

  if (!table || !dateInput || !tableBody) return;

  const OPEN_TIME = 9 * 60;
  const CLOSE_TIME = 17 * 60;
  const SLOT_DURATION = 15;
  const DEFAULT_CAPACITY = 10;

  function getTodayDate() {
    const now = new Date();
    const year = now.getFullYear();
    const month = String(now.getMonth() + 1).padStart(2, '0');
    const day = String(now.getDate()).padStart(2, '0');

    return `${year}-${month}-${day}`;
  }

  function formatTime(minutes) {
    const hour = Math.floor(minutes / 60);
    const minute = minutes % 60;
    const suffix = hour >= 12 ? 'PM' : 'AM';
    const displayHour = hour % 12 || 12;

    return `${displayHour}:${String(minute).padStart(2, '0')} ${suffix}`;
  }

  function getWindowLabel(start) {
    return `${formatTime(start)} – ${formatTime(start + SLOT_DURATION)}`;
  }

  function loadCapacityData() {
    let saved = null;

    try {
      saved = JSON.parse(
        localStorage.getItem(STORAGE_KEY) || 'null'
      );
    } catch (error) {
      console.error('Unable to load pickup capacity:', error);
    }

    // Migrate the previous array-based data to today's date
    if (Array.isArray(saved)) {
      const migrated = {
        [getTodayDate()]: {}
      };

      saved.forEach((slot) => {
        if (!slot || typeof slot.window !== 'string') return;

        migrated[getTodayDate()][slot.window] = {
          maxOrders: Number(slot.maxOrders) || DEFAULT_CAPACITY,
          bookedOrders: Math.max(0, Number(slot.bookedOrders) || 0)
        };
      });

      localStorage.setItem(
        STORAGE_KEY,
        JSON.stringify(migrated)
      );

      return migrated;
    }

    return saved && typeof saved === 'object' ? saved : {};
  }

  function getDaySlots(date) {
    const data = loadCapacityData();

    return data[date] || {};
  }

  function getSlotValues(daySlots, label) {
    const savedSlot = daySlots[label] || {};

    return {
      maxOrders: Number.isInteger(savedSlot.maxOrders) &&
        savedSlot.maxOrders > 0
          ? savedSlot.maxOrders
          : DEFAULT_CAPACITY,

      bookedOrders: Number.isInteger(savedSlot.bookedOrders) &&
        savedSlot.bookedOrders >= 0
          ? savedSlot.bookedOrders
          : 0
    };
  }

  function getStatus(maxOrders, bookedOrders) {
    const remaining = Math.max(0, maxOrders - bookedOrders);

    if (remaining === 0) {
      return { label: 'Full', className: 'full' };
    }

    if (remaining <= maxOrders * 0.3) {
      return { label: 'Almost Full', className: 'almost-full' };
    }

    return { label: 'Available', className: 'available' };
  }

  function renderCapacityTable() {
    const selectedDate = dateInput.value || getTodayDate();
    const daySlots = getDaySlots(selectedDate);

    const rows = [];

    for (
      let start = OPEN_TIME;
      start < CLOSE_TIME;
      start += SLOT_DURATION
    ) {
      const label = getWindowLabel(start);
      const slot = getSlotValues(daySlots, label);
      const remaining = Math.max(
        0,
        slot.maxOrders - slot.bookedOrders
      );

      const status = getStatus(
        slot.maxOrders,
        slot.bookedOrders
      );

      rows.push(`
        <tr data-slot-window="${label}">
          <td>${label}</td>
          <td>${slot.maxOrders}</td>
          <td>${slot.bookedOrders}</td>
          <td>${remaining}</td>
          <td>
            <span class="capacity-status ${status.className}">
              ${status.label}
            </span>
          </td>
          <td>
            <button
              class="edit-capacity-button"
              type="button"
            >
              Edit Limit
            </button>
          </td>
        </tr>
      `);
    }

    tableBody.innerHTML = rows.join('');
  }

  // Date picker
  dateInput.min = getTodayDate();
  dateInput.value = getTodayDate();

  dateInput.addEventListener('change', renderCapacityTable);

  // Edit capacity
  tableBody.addEventListener('click', (event) => {
    const button = event.target.closest('.edit-capacity-button');

    if (!button) return;

    const row = button.closest('tr');
    const label = row.dataset.slotWindow;
    const selectedDate = dateInput.value;

    const data = loadCapacityData();
    const daySlots = data[selectedDate] || {};
    const current = getSlotValues(daySlots, label);

    const input = window.prompt(
      `Maximum orders for ${label}:`,
      current.maxOrders
    );

    if (input === null) return;

    const newLimit = Number(input.trim());

    if (
      input.trim() === '' ||
      !Number.isInteger(newLimit) ||
      newLimit < 1
    ) {
      alert('Please enter a valid whole number greater than 0.');
      return;
    }

    if (newLimit < current.bookedOrders) {
      alert(
        `Cannot set the limit below ${current.bookedOrders} existing orders.`
      );
      return;
    }

    if (!data[selectedDate]) {
      data[selectedDate] = {};
    }

    data[selectedDate][label] = {
      maxOrders: newLimit,
      bookedOrders: current.bookedOrders
    };

    localStorage.setItem(
      STORAGE_KEY,
      JSON.stringify(data)
    );

    renderCapacityTable();
  });

  // Sync with Student reservations in other tabs
  window.addEventListener('storage', (event) => {
    if (event.key === STORAGE_KEY) {
      renderCapacityTable();
    }
  });
  window.addEventListener('smartbite:capacity-updated', () => {
  renderCapacityTable();
});

  renderCapacityTable();
})();

 
/* =========================
   SmartBite Staff Orders
========================= */

(() => {
  const STORAGE_KEY = 'smartbiteOrders';

  const tableBody = document.querySelector(
    '.orders-table tbody'
  );

  if (!tableBody) return;

  const statuses = [
    'Pending',
    'Confirmed',
    'Preparing',
    'Ready for Pickup',
    'Completed',
    'Cancelled'
  ];

  function loadOrders() {
    try {
      const data = JSON.parse(
        localStorage.getItem(STORAGE_KEY) || '[]'
      );

      return Array.isArray(data) ? data : [];
    } catch (error) {
      console.error('Unable to load orders:', error);
      return [];
    }
  }

  function escapeHTML(value) {
    return String(value ?? '').replace(/[&<>"']/g, (character) => ({
      '&': '&amp;',
      '<': '&lt;',
      '>': '&gt;',
      '"': '&quot;',
      "'": '&#39;'
    })[character]);
  }

  function getOrderStatusClass(status) {
    const classes = {
      'Pending': 'status-pending',
      'Confirmed': 'status-pending',
      'Preparing': 'status-preparing',
      'Ready for Pickup': 'status-ready',
      'Completed': 'status-completed',
      'Cancelled': 'status-cancelled'
    };

    return classes[status] || 'status-pending';
  }

  function renderStaffOrders() {
    const orders = loadOrders();

    if (orders.length === 0) {
      tableBody.innerHTML = `
        <tr>
          <td colspan="7">No orders received yet.</td>
        </tr>
      `;
    } else {
      tableBody.innerHTML = orders.map((order) => {
        const orderId = String(order.orderId || order.id || '');
        const customer = order.customer?.fullName || 'Student';
        const itemCount = (order.items || []).reduce(
          (total, item) => total + Number(item.quantity || 0),
          0
        );

        const orderDate = new Date(
          order.confirmedAt || order.createdAt
        );

        const time = Number.isNaN(orderDate.getTime())
          ? '—'
          : orderDate.toLocaleTimeString('en-MY', {
              hour: 'numeric',
              minute: '2-digit'
            });

        const status = statuses.includes(order.status)
          ? order.status
          : 'Pending';

        return `
          <tr>
            <td>#${escapeHTML(orderId)}</td>
            <td>${escapeHTML(customer)}</td>
            <td>${itemCount} items</td>
            <td>RM ${Number(order.total || 0).toFixed(2)}</td>
            <td>${escapeHTML(time)}</td>

            <td>
              <span class="order-status ${getOrderStatusClass(status)}">
                ${escapeHTML(status)}
              </span>
            </td>

            <td class="staff-order-actions">

  <select
    class="staff-order-status-select"
    data-order-id="${escapeHTML(orderId)}"
    aria-label="Update status for order ${escapeHTML(orderId)}"
  >
    ${statuses.map((option) => `
      <option
        value="${option}"
        ${option === status ? 'selected' : ''}
      >
        ${option}
      </option>
    `).join('')}
  </select>

  <button
    class="staff-view-order-button"
    type="button"
    data-order-id="${escapeHTML(orderId)}"
  >
    View
  </button>

</td>
          </tr>
        `;
      }).join('');
    }

    // Update order summary cards
    const pending = orders.filter(
      (order) => order.status === 'Pending' || order.status === 'Confirmed'
    ).length;

    const preparing = orders.filter(
      (order) => order.status === 'Preparing'
    ).length;

    const ready = orders.filter(
      (order) => order.status === 'Ready for Pickup'
    ).length;

    const completed = orders.filter(
      (order) => order.status === 'Completed'
    ).length;

    document.getElementById('pending-count').textContent = pending;
    document.getElementById('preparing-count').textContent = preparing;
    document.getElementById('ready-count').textContent = ready;
    document.getElementById('completed-count').textContent = completed;
  }

  // Update order status
  
/* =========================
   Order Inventory & Cancellation
========================= */

// Demo ingredient usage per food item.
// Quantities must use the same units as Ingredient Inventory.
const FOOD_INGREDIENT_USAGE = {
  1:  { 1: 0.15, 3: 1 },       // Nasi Lemak
  2:  { 1: 0.15, 2: 0.18 },   // Chicken Rice
  3:  { 1: 0.18, 3: 1 },      // Nasi Goreng
  4:  { 1: 0.15, 2: 0.20 },   // Nasi Ayam Penyet
  5:  { 3: 1, 4: 0.18 },       // Mee Goreng
  6:  { 4: 0.18 },             // Char Kuey Teow
  7:  { 4: 0.18 },             // Curry Mee
  8:  { 2: 0.15, 4: 0.15 },   // Chicken Noodle Soup
  9:  { 5: 0.10 },             // Curry Puff
  10: { 5: 0.15 },             // French Fries
  11: { 2: 0.12 },             // Chicken Nuggets
  12: {},                      // Spring Rolls
  13: { 6: 0.03 },             // Iced Milo
  14: { 7: 0.01 },             // Teh Tarik
  15: { 7: 0.01 },             // Lemon Tea
  16: { 8: 0.25 }              // Orange Juice
};

const INVENTORY_KEY = 'smartbiteIngredients';
const CAPACITY_KEY = 'smartbitePickupCapacity';

function loadCurrentInventory() {
  let saved = [];

  try {
    saved = JSON.parse(
      localStorage.getItem(INVENTORY_KEY) || '[]'
    );
  } catch (error) {
    console.error('Unable to load inventory:', error);
  }

  const savedMap = new Map(
    Array.isArray(saved)
      ? saved.map(item => [Number(item.id), Number(item.quantity)])
      : []
  );

  return vendorIngredients.map(item => ({
    ...item,
    quantity: savedMap.has(item.id)
      ? savedMap.get(item.id)
      : item.quantity
  }));
}

function saveCurrentInventory(inventory) {
  localStorage.setItem(
    INVENTORY_KEY,
    JSON.stringify(
      inventory.map(item => ({
        id: item.id,
        quantity: item.quantity
      }))
    )
  );

  // Update the existing Staff inventory data
  inventory.forEach(updated => {
    const original = vendorIngredients.find(
      item => item.id === updated.id
    );

    if (original) {
      original.quantity = updated.quantity;
    }

    const button = inventoryList?.querySelector(
      `.edit-stock-button[data-ingredient-id="${updated.id}"]`
    );

    const row = button?.closest('tr');

    if (row) {
      row.cells[1].textContent =
        `${updated.quantity} ${updated.unit}`;

      const badge = row.querySelector('.inventory-status');

      if (badge) {
        const status = getInventoryStatus(updated);
        badge.textContent = status.label;
        badge.className =
          `inventory-status ${status.className}`;
      }
    }
  });

  updateFoodAvailability();
}

function calculateOrderIngredientUsage(order) {
  const usage = {};

  (order.items || []).forEach(item => {
    const itemUsage =
      FOOD_INGREDIENT_USAGE[Number(item.id)] || {};

    const quantity = Number(item.quantity) || 0;

    Object.entries(itemUsage).forEach(([id, amount]) => {
      usage[id] = (usage[id] || 0) +
        amount * quantity;
    });

    // Additional ingredient consumption from customizations
    const customizations = item.customizations || {};

    if (customizations.ricePortion === 'extra') {
      usage[1] = (usage[1] || 0) + 0.10 * quantity;
    }

    if (customizations.noodlePortion === 'extra') {
      usage[4] = (usage[4] || 0) + 0.10 * quantity;
    }

    if (customizations.addEgg === 'yes') {
      usage[3] = (usage[3] || 0) + quantity;
    }
  });

  return usage;
}

// Deduct inventory only once per order
function deductOrderInventory(order) {
  if (order.inventoryDeducted) {
    return { success: true };
  }

  const inventory = loadCurrentInventory();
  const usage = calculateOrderIngredientUsage(order);

  // Check all ingredients before deducting anything
  for (const [id, amount] of Object.entries(usage)) {
    const ingredient = inventory.find(
      item => item.id === Number(id)
    );

    if (!ingredient || ingredient.quantity < amount) {
      return {
        success: false,
        message: `Insufficient stock for ${ingredient?.name || `Ingredient #${id}`}.`
      };
    }
  }

  // Deduct after all checks pass
  Object.entries(usage).forEach(([id, amount]) => {
    const ingredient = inventory.find(
      item => item.id === Number(id)
    );

    ingredient.quantity = Number(
      (ingredient.quantity - amount).toFixed(3)
    );
  });

  order.inventoryDeducted = true;
  order.inventoryUsage = usage;

  saveCurrentInventory(inventory);

  return { success: true };
}

// Restore deducted stock when order is cancelled
function restoreOrderInventory(order) {
  if (!order.inventoryDeducted || order.inventoryRestored) {
    return;
  }

  const inventory = loadCurrentInventory();

  Object.entries(order.inventoryUsage || {}).forEach(([id, amount]) => {
    const ingredient = inventory.find(
      item => item.id === Number(id)
    );

    if (ingredient) {
      ingredient.quantity = Number(
        (ingredient.quantity + amount).toFixed(3)
      );
    }
  });

  order.inventoryRestored = true;
  order.inventoryDeducted = false;

  saveCurrentInventory(inventory);
}

// Release pickup capacity when an order is cancelled
function releaseOrderCapacity(order) {
  if (order.capacityReleased || !order.pickup) return;

  let capacityData;

  try {
    capacityData = JSON.parse(
      localStorage.getItem(CAPACITY_KEY) || '{}'
    );
  } catch (error) {
    console.error('Unable to read pickup capacity:', error);
    return;
  }

  if (Array.isArray(capacityData)) {
    alert('Please refresh Staff Dashboard to migrate old capacity data.');
    return;
  }

  const date = order.pickup.date;
  const windowName = order.pickup.window;

  const slot = capacityData?.[date]?.[windowName];

  if (!slot || slot.bookedOrders <= 0) return;

  slot.bookedOrders -= 1;

  localStorage.setItem(
    CAPACITY_KEY,
    JSON.stringify(capacityData)
  );

  order.capacityReleased = true;

  // Refresh Staff capacity table in this same tab
  window.dispatchEvent(
    new CustomEvent('smartbite:capacity-updated')
  );
}

// Change order status
tableBody.addEventListener('change', (event) => {
  const select = event.target.closest(
    '.staff-order-status-select'
  );

  if (!select) return;

  const orderId = select.dataset.orderId;
  const newStatus = select.value;

  const orders = loadOrders();

  const order = orders.find(
    item => String(item.orderId || item.id) === orderId
  );

  if (!order) return;

  // Completed and Cancelled orders are terminal
  if (['Completed', 'Cancelled'].includes(order.status)) {
    renderStaffOrders();
    alert('This order is already closed and cannot be changed.');
    return;
  }

  if (!statuses.includes(newStatus)) return;

  // Cancel order
  if (newStatus === 'Cancelled') {
    const confirmCancel = window.confirm(
      `Cancel order #${orderId}? Reserved pickup capacity will be released and deducted inventory will be restored.`
    );

    if (!confirmCancel) {
      renderStaffOrders();
      return;
    }

    restoreOrderInventory(order);
    releaseOrderCapacity(order);

    order.status = 'Cancelled';
    order.cancelledAt = new Date().toISOString();
  }

  // Deduct inventory when accepted or preparation begins
  else if (
    ['Confirmed', 'Preparing', 'Ready for Pickup', 'Completed']
      .includes(newStatus) &&
    !order.inventoryDeducted
  ) {
    const result = deductOrderInventory(order);

    if (!result.success) {
      renderStaffOrders();

      alert(
        `Cannot process this order.\n${result.message}\nPlease check Ingredient Inventory.`
      );

      return;
    }

    order.status = newStatus;
  }

  else {
    order.status = newStatus;
  }

  order.statusUpdatedAt = new Date().toISOString();

  
   localStorage.setItem(
  STORAGE_KEY,
  JSON.stringify(orders)
);

renderStaffOrders();

window.dispatchEvent(
  new CustomEvent('smartbite:orders-updated')
); 
});


/* =========================
   Staff View Order Details
========================= */

tableBody.addEventListener('click', (event) => {

  const button = event.target.closest('.staff-view-order-button');

  if (!button) return;

  const order = loadOrders().find(
    (item) =>
      String(item.orderId || item.id) === button.dataset.orderId
  );

  if (!order) return;

  // Remove previous modal
  document.querySelector('.staff-order-modal')?.remove();

  const modal = document.createElement('div');
  modal.className = 'staff-order-modal';

  const customizationLabels = {
    ricePortion: {
      regular: 'Regular Rice',
      extra: 'Extra Rice'
    },
    noodlePortion: {
      regular: 'Regular Noodles',
      extra: 'Extra Noodles'
    },
    spiceLevel: {
      mild: 'Mild',
      medium: 'Medium',
      'extra-spicy': 'Extra Spicy'
    },
    addEgg: {
      no: 'No Extra Egg',
      yes: 'Add Egg'
    },
    sauce: {
      regular: 'Regular Sauce',
      extra: 'Extra Sauce'
    },
    portion: {
      regular: 'Regular Portion',
      extra: 'Extra Portion'
    },
    iceLevel: {
      normal: 'Normal Ice',
      less: 'Less Ice',
      none: 'No Ice'
    },
    sugarLevel: {
      normal: 'Normal Sugar',
      less: 'Less Sugar',
      none: 'No Sugar'
    }
  };

  const addOnRules = {
    Rice: { ricePortion: { extra: 1.5 }, addEgg: { yes: 1 } },
    Noodles: { noodlePortion: { extra: 1.5 }, addEgg: { yes: 1 } },
    Snacks: { sauce: { extra: 0.5 }, portion: { extra: 2 } },
    Drinks: {}
  };

  const itemsHTML = (order.items || []).map((item) => {

    const options = item.customizations || {};
    const rules = addOnRules[item.category] || {};

    const addOn = Object.entries(options).reduce(
      (total, [key, value]) =>
        total + (rules[key]?.[value] || 0),
      0
    );

    const itemTotal =
      (Number(item.price) + addOn) * item.quantity;

    const labels = Object.entries(options)
      .map(([key, value]) => customizationLabels[key]?.[value])
      .filter(Boolean);

    return `
      <div class="staff-detail-item">
        <div>
          <strong>${escapeHTML(item.name)} × ${item.quantity}</strong>
          <p>Base Price: RM ${Number(item.price).toFixed(2)}</p>
          ${labels.length
            ? `<small>${labels.map(escapeHTML).join(' · ')}</small>`
            : ''
          }
        </div>

        <strong>RM ${itemTotal.toFixed(2)}</strong>
      </div>
    `;
  }).join('');

  const pickupDate = order.pickup?.date
    ? new Date(`${order.pickup.date}T00:00:00`).toLocaleDateString(
        'en-MY',
        { day: 'numeric', month: 'long', year: 'numeric' }
      )
    : 'Not selected';

  modal.innerHTML = `
    <div class="staff-order-modal-content">

      <div class="staff-modal-heading">
        <div>
          <p class="header-eyebrow">ORDER DETAILS</p>
          <h2>Order #${escapeHTML(order.orderId || order.id)}</h2>
        </div>

        <button class="staff-modal-close" type="button">×</button>
      </div>

      <div class="staff-detail-section">
        <h3>Customer Information</h3>
        <p>Name: ${escapeHTML(order.customer?.fullName || '—')}</p>
        <p>Student ID: ${escapeHTML(order.customer?.campusId || '—')}</p>
        <p>Email: ${escapeHTML(order.customer?.email || '—')}</p>
      </div>

      <div class="staff-detail-section">
        <h3>Ordered Items</h3>
        ${itemsHTML}
      </div>

      <div class="staff-detail-section">
        <h3>Pickup Information</h3>
        <p>Date: ${escapeHTML(pickupDate)}</p>
        <p>Time: ${escapeHTML(order.pickup?.window || 'Not selected')}</p>
      </div>

      <div class="staff-detail-section">
        <h3>Payment Information</h3>
        <p>${order.paymentMethod === 'online'
          ? 'Online Payment (Demo)'
          : 'Pay at Counter'}
        </p>
      </div>

      <div class="staff-detail-total">
        <span>Order Total</span>
        <strong>RM ${Number(order.total || 0).toFixed(2)}</strong>
      </div>

    </div>
  `;

  document.body.appendChild(modal);

  modal.querySelector('.staff-modal-close').addEventListener('click', () => {
    modal.remove();
  });

  modal.addEventListener('click', (event) => {
    if (event.target === modal) {
      modal.remove();
    }
  });

});

  // Initial display
  renderStaffOrders();

  // Refresh when another tab updates orders
  window.addEventListener('storage', (event) => {
    if (event.key === STORAGE_KEY) {
      renderStaffOrders();
    }
  });

})();
 

/* =========================
   Dynamic Sales Insights
========================= */

function renderDynamicSalesInsights() {
  const orders = sbLoadOrders();
  const currentWeek = sbGetPeriodRange('week', 0);
  const previousWeek = sbGetPeriodRange('week', 1);

  const thisWeekOrders = orders.filter(order =>
    sbIsWithinRange(order, currentWeek)
  );

  const previousWeekOrders = orders.filter(order =>
    sbIsWithinRange(order, previousWeek)
  );

  const foodSales = {};

  vendorMenuItems.forEach(food => {
    foodSales[food.id] = {
      ...food,
      sold: 0,
      revenue: 0
    };
  });

  const hourlyOrders = {};

  for (let hour = 9; hour <= 16; hour++) {
    hourlyOrders[hour] = 0;
  }

  thisWeekOrders.forEach(order => {
    const date = sbGetOrderDate(order);

    if (date && date.getHours() >= 9 && date.getHours() <= 16) {
      hourlyOrders[date.getHours()]++;
    }

    sbGetAllocatedItems(order).forEach(item => {
      if (!foodSales[item.id]) return;

      foodSales[item.id].sold += item.quantity;
      foodSales[item.id].revenue += item.revenue;
    });
  });
  // 1. Bundle recommendation based on actual orders
  const bundlePairs = {};

  thisWeekOrders.forEach(order => {
    const orderItems = sbGetItemDetails(order);

    const foods = orderItems.filter(
      item => item.category !== 'Drinks'
    );

    const drinks = orderItems.filter(
      item => item.category === 'Drinks'
    );

    foods.forEach(food => {
      drinks.forEach(drink => {
        const key = `${food.id}-${drink.id}`;

        if (!bundlePairs[key]) {
          bundlePairs[key] = {
            foodName: food.name,
            drinkName: drink.name,
            orders: 0
          };
        }

        bundlePairs[key].orders++;
      });
    });
  });

  const topBundlePair = Object.values(bundlePairs)
    .sort((a, b) => b.orders - a.orders)[0];

  const bundleElement = document.getElementById(
    'insight-bundle-action'
  );

  if (bundleElement) {
    bundleElement.textContent = topBundlePair
      ? `${topBundlePair.foodName} and ${topBundlePair.drinkName} were ordered together in ${topBundlePair.orders} order(s) this week. Consider creating a bundle promotion.`
      : 'Not enough food and drink orders together yet to identify a popular bundle.';
  }
  
    // 2. Identify the quietest hours
  const hourEntries = Object.entries(hourlyOrders);

  const totalBusinessHourOrders = hourEntries.reduce(
    (total, [, count]) => total + count,
    0
  );

  const hourElement = document.getElementById(
    'insight-hour-action'
  );

  if (hourElement) {
    if (totalBusinessHourOrders === 0) {
      hourElement.textContent =
        'No orders were recorded between 9 AM and 4 PM this week. More data is needed to identify quiet hours.';
    } else {
      const lowestCount = Math.min(
        ...hourEntries.map(([, count]) => count)
      );

      const quietestHours = hourEntries
        .filter(([, count]) => count === lowestCount)
        .map(([hour]) =>
          new Date(2000, 0, 1, Number(hour))
            .toLocaleTimeString('en-MY', {
              hour: 'numeric',
              hour12: true
            })
        );

      hourElement.textContent =
        `The quietest recorded time(s) this week: ${quietestHours.join(', ')} (${lowestCount} order(s) each). Consider running a promotion during these hours.`;
    }
  }

  
  // 3. Identify slow-moving food
  const allFoodSales = Object.values(foodSales);

  const slowFood = [...allFoodSales]
    .sort((a, b) => a.sold - b.sold)[0];

  const hasFoodSales = allFoodSales.some(
    food => food.sold > 0
  );

  const slowElement = document.getElementById(
    'insight-slow-action'
  );

  if (slowElement) {
    if (!thisWeekOrders.length || !hasFoodSales || !slowFood) {
      slowElement.textContent =
        'No food sales have been recorded this week yet. Review this after receiving more orders.';
    } else if (slowFood.sold === 0) {
      slowElement.textContent =
        `${slowFood.name} has not been sold this week. Consider creating a promotion or improving its menu visibility.`;
    } else {
      slowElement.textContent =
        `${slowFood.name} has the lowest recorded sales (${slowFood.sold} sold). Consider reviewing its promotion or menu placement.`;
    }
  }

  // 4. Compare category performance with previous week
  const currentCategories = sbGetCategorySales(thisWeekOrders);
  const previousCategories = sbGetCategorySales(previousWeekOrders);

  const trendElement = document.getElementById(
    'insight-trend-action'
  );

  if (trendElement) {
    if (!currentCategories.length) {
      trendElement.textContent =
        'Sales trends will appear when orders have been recorded this week.';
    } else {
      const topCategory = currentCategories[0];

      const previousValue =
        previousCategories.find(
          item => item.name === topCategory.name
        )?.revenue || 0;

      if (previousValue > 0) {
        const change =
          ((topCategory.revenue - previousValue) / previousValue) * 100;

        if (change > 0) {
          trendElement.textContent =
            `${topCategory.name} is your highest-revenue category this week. Revenue increased by ${change.toFixed(1)}% compared with last week.`;
        } else if (change < 0) {
          trendElement.textContent =
            `${topCategory.name} is your highest-revenue category this week, but revenue decreased by ${Math.abs(change).toFixed(1)}% compared with last week.`;
        } else {
          trendElement.textContent =
            `${topCategory.name} remains your highest-revenue category, with revenue unchanged from last week.`;
        }
      } else {
        trendElement.textContent =
          `${topCategory.name} is your highest-revenue category this week, generating ${sbFormatRM(topCategory.revenue)}. No revenue was recorded for this category last week.`;
      }
    }
  }

}

renderDynamicSalesInsights();

window.addEventListener('storage', event => {
  if (event.key === SB_ORDERS_KEY) {
    renderDynamicSalesInsights();
  }
});

window.addEventListener('smartbite:orders-updated', () => {
  renderSalesDashboard();
  renderDynamicSalesInsights();
});

/* =========================
   SmartBite Discount Manager
========================= */

(() => {
  const PROMO_KEY = 'smartbiteActivePromotions';

  const recommendationGrid = document.getElementById(
    'discount-recommendation-grid'
  );

  const activeList = document.getElementById(
    'active-promotions-list'
  );

  if (!recommendationGrid || !activeList) return;

  const recommendations = [
    {
      id: 'fries-15',
      title: 'Slow-Moving Food Promotion',
      offer: '15% OFF',
      description: 'Encourage more customers to purchase French Fries.',
      reason: 'Based on the demo sales data, this item has room for improvement.',
      promotion: {
        id: 'fries-15',
        name: 'French Fries 15% OFF',
        type: 'item',
        itemId: 10,
        percent: 15
      }
    },
    {
      id: 'nasi-milo-bundle',
      title: 'Smart Bundle Recommendation',
      offer: 'RM 9.90',
      description: 'Combine Nasi Lemak and Iced Milo into one attractive bundle.',
      reason: 'Encourage customers to purchase food and drinks together.',
      promotion: {
        id: 'nasi-milo-bundle',
        name: 'Nasi Lemak + Iced Milo Bundle',
        type: 'bundle',
        itemIds: [1, 13],
        bundlePrice: 9.90
      }
    },
    {
      id: 'order-10',
      title: 'Order Value Promotion',
      offer: '10% OFF',
      description: 'Give customers a discount when they spend at least RM 20.',
      reason: 'Encourage larger orders and increase average order value.',
      promotion: {
        id: 'order-10',
        name: '10% OFF Orders Above RM 20',
        type: 'order',
        minSpend: 20,
        percent: 10,
        maxDiscount: 5
      }
    }
  ];

  function getActivePromotions() {
    try {
      const data = JSON.parse(
        localStorage.getItem(PROMO_KEY) || '[]'
      );

      return Array.isArray(data) ? data : [];
    } catch (error) {
      console.error('Unable to load promotions:', error);
      return [];
    }
  }

  function savePromotions(promotions) {
    localStorage.setItem(
      PROMO_KEY,
      JSON.stringify(promotions)
    );
  }

  function renderPromotions() {
    const activePromotions = getActivePromotions();

    recommendationGrid.innerHTML = recommendations.map((item) => {
      const active = activePromotions.some(
        (promo) => promo.id === item.id
      );

      return `
        <article class="discount-recommendation-card">

          <span class="discount-offer-label">
            ${item.offer}
          </span>

          <h3>${item.title}</h3>
          <p>${item.description}</p>
          <p>${item.reason}</p>

          <button
            type="button"
            class="${active ? 'is-active' : ''}"
            data-toggle-promo="${item.id}"
          >
            ${active ? '✓ Active · Deactivate' : 'Activate Discount'}
          </button>

        </article>
      `;
    }).join('');

    activeList.innerHTML = activePromotions.length
      ? activePromotions.map((promo) => `
          <div class="active-promotion-row">
            <strong>${promo.name}</strong>
            <button
              class="promotion-disable-button"
              type="button"
              data-remove-promo="${promo.id}"
            >
              Deactivate
            </button>
          </div>
        `).join('')
      : '<p>No active promotions yet.</p>';
  }

  recommendationGrid.addEventListener('click', (event) => {
    const button = event.target.closest('[data-toggle-promo]');

    if (!button) return;

    const promoId = button.dataset.togglePromo;
    const promotions = getActivePromotions();

    const existingIndex = promotions.findIndex(
      (promo) => promo.id === promoId
    );

    if (existingIndex >= 0) {
      promotions.splice(existingIndex, 1);
    } else {
      const recommendation = recommendations.find(
        (item) => item.id === promoId
      );

      if (recommendation) {
        promotions.push({
          ...recommendation.promotion,
          active: true
        });
      }
    }

    savePromotions(promotions);
    renderPromotions();
  });

  activeList.addEventListener('click', (event) => {
    const button = event.target.closest('[data-remove-promo]');

    if (!button) return;

    const promotions = getActivePromotions().filter(
      (promo) => promo.id !== button.dataset.removePromo
    );

    savePromotions(promotions);
    renderPromotions();
  });

  renderPromotions();
})();
