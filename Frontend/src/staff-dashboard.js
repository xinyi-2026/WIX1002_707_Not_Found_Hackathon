const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL;

const dateElement = document.getElementById('current-date');

if (dateElement) {
  dateElement.textContent = new Date().toLocaleDateString('en-MY', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
    year: 'numeric'
  });
}

const runAIInsightsButton = document.getElementById('run-ai-insights-btn');

if (runAIInsightsButton) {
  runAIInsightsButton.onclick = async () => {
    runAIInsightsButton.textContent = '⏳ Analysing Sales Data...';
    runAIInsightsButton.disabled = true;

    try {
      const response = await fetch(`${API_BASE_URL}/ai/insights`);
      if (!response.ok) {
        throw new Error(`The backend returned HTTP ${response.status}.`);
      }

      const data = await response.json();
      if (!data?.success) {
        throw new Error(data?.error || 'The backend could not generate insights.');
      }

      document.getElementById('insight-bundle-action').textContent = data.bundle || '';
      document.getElementById('insight-hour-action').textContent = data.happyHour || '';
      document.getElementById('insight-slow-action').textContent = data.slowMoving || '';
      document.getElementById('insight-trend-action').textContent = data.salesTrend || '';
    } catch (error) {
      console.error('Unable to load AI insights:', error);
      const detail = error instanceof Error ? error.message : String(error);
      alert(
        `Could not load AI insights: ${detail}\n` +
        `Check that the Java backend is running at ${API_BASE_URL}.`
      );
    } finally {
      runAIInsightsButton.textContent = '✦ Refresh AI Insights';
      runAIInsightsButton.disabled = false;
    }
  };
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
    const rawFoodId = item.foodId ?? item.id;
    const foodId = Number(
      String(rawFoodId ?? '').replace(/^F/i, '')
    );

    const quantity = Math.max(0, Number(item.quantity) || 0);
    const price = Math.max(0, Number(item.price) || 0);

    return {
      id: foodId,
      name: item.name || `Food #${rawFoodId || '?'}`,
      category: item.category || 'Others',
      quantity,
      subtotal: price * quantity
    };
  }).filter(item => item.quantity > 0 && Number.isFinite(item.id));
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

const orders = sbLoadOrders().filter(
  order => order.status !== 'Cancelled'
);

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

  const orders = sbLoadOrders().filter(
  order => order.status !== 'Cancelled'
);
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

    sbDonutChart.data.datasets[0].backgroundColor =
        categoryLabels.map(
            (_, index) => categoryColors[index % categoryColors.length]
        );

    sbDonutChart.update();
  }else {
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
  const nameElement = document.getElementById('selected-category');
  const shareElement = document.getElementById('selected-category-share');

  if (nameElement) nameElement.textContent = 'No sales yet';
  if (shareElement) shareElement.textContent = '0%';
}
}

/* Popular Foods */

const popularFoodGrid = document.getElementById('popular-food-grid');


const sbFoodImages = {
  1: ['classic', '0% 0%'],
  2: ['expanded', '0% 0%'],
  3: ['expanded', '33.333% 0%'],
  4: ['expanded', '66.666% 0%'],
  5: ['expanded', '100% 0%'],
  6: ['classic', '100% 0%'],
  7: ['expanded', '0% 50%'],
  8: ['expanded', '33.333% 50%'],
  9: ['expanded', '66.666% 50%'],
  10: ['expanded', '100% 50%'],
  11: ['classic', '0% 100%'],
  12: ['expanded', '0% 100%'],
  13: ['classic', '50% 100%'],
  14: ['classic', '100% 100%'],
  15: ['expanded', '33.333% 100%']
};


function renderPopularFoods() {
  if (!popularFoodGrid) return;

  const range = sbGetPeriodRange('week');

const orders = sbLoadOrders().filter(order => {
  const date = sbGetOrderDate(order);

  return (
    order.status !== 'Cancelled' &&
    date &&
    date >= range.start &&
    date < range.end
  );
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
   const imageId = Number(String(food.id).replace(/^F/i, ''));
const image = sbFoodImages[imageId] || ['expanded', '0% 0%'];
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

try {
  renderSalesDashboard();
} catch (error) {
  console.error('Dashboard rendering error:', error);
}



// Sidebar navigation state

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
  selectedView.style.visibility = 'visible';
  selectedView.style.opacity = '1';
  } else {
    console.error('Dashboard view not found:', page.viewId);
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

// Open the correct view when arriving from another page
const initialHash = window.location.hash;

if (initialHash) {
  const initialLink = document.querySelector(
    `.sidebar-link[href$="${initialHash}"]`
  );

  if (initialLink) {
    initialLink.click();
  }
}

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

const defaultVendorMenuItems = [
  { id: 1, foodId: 'F001', name: 'Chicken Rice', description: 'Tender roasted chicken, fragrant rice and crisp cucumber.', price: 8.9, category: 'Rice', sheet: 'classic', position: '0% 0%', available: true },
  { id: 2, foodId: 'F002', name: 'Nasi Lemak', description: 'Coconut rice with sambal, egg, anchovies and crunchy peanuts.', price: 7.5, category: 'Rice', sheet: 'expanded', position: '0% 0%', available: true },
  { id: 3, foodId: 'F003', name: 'Nasi Ayam Penyet', description: 'Crispy smashed chicken with steamed rice and fiery sambal.', price: 10.9, category: 'Rice', sheet: 'expanded', position: '33.333% 0%', available: true },
  { id: 4, foodId: 'F004', name: 'Mee Goreng', description: 'Wok-fried yellow noodles with tofu, egg and vegetables.', price: 8.0, category: 'Noodles', sheet: 'expanded', position: '66.666% 0%', available: true },
  { id: 5, foodId: 'F005', name: 'Char Kuey Teow', description: 'Smoky flat rice noodles with prawns, egg and bean sprouts.', price: 9.5, category: 'Noodles', sheet: 'expanded', position: '100% 0%', available: true },
  { id: 6, foodId: 'F006', name: 'Curry Mee', description: 'Rich coconut curry broth with noodles, tofu and fresh herbs.', price: 9.9, category: 'Noodles', sheet: 'classic', position: '100% 0%', available: true },
  { id: 7, foodId: 'F007', name: 'Chicken Noodle Soup', description: 'Clear comforting broth with chicken, noodles and spring onion.', price: 8.9, category: 'Noodles', sheet: 'expanded', position: '0% 50%', available: true },
  { id: 8, foodId: 'F008', name: 'Curry Puff', description: 'Flaky golden pastry filled with fragrant potato curry.', price: 2.5, category: 'Snacks', sheet: 'expanded', position: '33.333% 50%', available: true },
  { id: 9, foodId: 'F009', name: 'French Fries', description: 'Crispy golden fries seasoned lightly and served hot.', price: 4.5, category: 'Snacks', sheet: 'expanded', position: '66.666% 50%', available: true },
  { id: 10, foodId: 'F010', name: 'Chicken Nuggets', description: 'Crunchy bite-sized chicken pieces with chilli dipping sauce.', price: 6.5, category: 'Snacks', sheet: 'expanded', position: '100% 50%', available: true },
  { id: 11, foodId: 'F011', name: 'Spring Rolls', description: 'Golden vegetable rolls served with sweet chilli dip.', price: 5.5, category: 'Snacks', sheet: 'classic', position: '0% 100%', available: true },
  { id: 12, foodId: 'F012', name: 'Iced Milo', description: 'Chilled chocolate malt drink poured over plenty of ice.', price: 3.5, category: 'Drinks', sheet: 'expanded', position: '0% 100%', available: true },
  { id: 13, foodId: 'F013', name: 'Teh Tarik', description: 'Creamy pulled milk tea with a light frothy top.', price: 3.0, category: 'Drinks', sheet: 'classic', position: '50% 100%', available: true },
  { id: 14, foodId: 'F014', name: 'Lemon Tea', description: 'Refreshing black tea with bright lemon and plenty of ice.', price: 3.5, category: 'Drinks', sheet: 'classic', position: '100% 100%', available: true },
  { id: 15, foodId: 'F015', name: 'Orange Juice', description: 'Fresh and vibrant orange juice served perfectly chilled.', price: 4.5, category: 'Drinks', sheet: 'expanded', position: '33.333% 100%', available: true }
]

/* =========================
   Add New Food Item
========================= */

const MENU_STORAGE_KEY = 'smartbiteVendorMenuItems';
const DELETED_MENU_ITEMS_KEY = 'smartbiteDeletedMenuItems';
// Load saved menu items
function loadVendorMenuItems() {
  try {
    const saved = JSON.parse(
      localStorage.getItem(MENU_STORAGE_KEY) || 'null'
    );

    const deletedIds = JSON.parse(
      localStorage.getItem(DELETED_MENU_ITEMS_KEY) || '[]'
    );

    const deletedSet = new Set(
      Array.isArray(deletedIds) ? deletedIds.map(Number) : []
    );

    const savedItems = Array.isArray(saved) ? saved : [];

    const savedMap = new Map(
      savedItems.map(item => [Number(item.id), item])
    );

    const defaultIds = new Set(
      defaultVendorMenuItems.map(item => Number(item.id))
    );

    // Restore original items, except deleted ones.
    const originalFoods = defaultVendorMenuItems
  .filter(item => !deletedSet.has(Number(item.id)))
  .map(item => {
    const savedItem = savedMap.get(Number(item.id)) || {};

    return {
      ...item,
      ...savedItem,

      // Always use the latest default image mapping
      sheet: item.sheet,
      position: item.position,

      // Preserve the original backend food ID
      foodId: item.foodId
    };
  });

    // Keep newly added items, except deleted ones.
    const newFoods = savedItems.filter(item =>
      !defaultIds.has(Number(item.id)) &&
      !deletedSet.has(Number(item.id))
    );

    return [...originalFoods, ...newFoods];

  } catch (error) {
    console.error('Unable to load menu items:', error);
    return [...defaultVendorMenuItems];
  }
}

let vendorMenuItems = loadVendorMenuItems();
window.smartbiteGetStaffMenu = () => vendorMenuItems;
const vendorIngredients = [
  {
    id: 'I001',
    name: 'Rice',
    quantity: 20,
    unit: 'kg',
    reorderLevel: 5,
    usedIn: 'Nasi Lemak, Chicken Rice, Nasi Goreng'
  },
  {
    id: 'I002',
    name: 'Chicken',
    quantity: 0,
    unit: 'kg',
    reorderLevel: 3,
    usedIn: 'Chicken Rice, Nasi Ayam Penyet, Chicken Noodle Soup'
  },
  {
    id: 'I003',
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
  usedIn: 'Curry Puff, French Fries'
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
// Save menu items
function saveVendorMenuItems() {
  const menuItems = [
    ...defaultVendorMenuItems.map(defaultItem => {
      const updatedItem = vendorMenuItems.find(
        item => Number(item.id) === Number(defaultItem.id)
      );

      return updatedItem || defaultItem;
    }),
    ...vendorMenuItems.filter(item =>
      !defaultVendorMenuItems.some(
        defaultItem => Number(defaultItem.id) === Number(item.id)
      )
    )
  ];

  localStorage.setItem(
    MENU_STORAGE_KEY,
    JSON.stringify(menuItems)
  );
}

// HTML escaping
function escapeFoodHTML(value) {
  return String(value ?? '').replace(/[&<>"']/g, character => ({
    '&': '&amp;',
    '<': '&lt;',
    '>': '&gt;',
    '"': '&quot;',
    "'": '&#39;'
  })[character]);
}

// Add New Item button
const addFoodButton = document.getElementById('add-food-button');
const addFoodForm = document.getElementById('add-food-form');
let editingFoodId = null;
const cancelAddFood = document.getElementById('cancel-add-food');
const newFoodIngredientsContainer = document.getElementById(
  'new-food-ingredients'
);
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

let selectedFoodRelationships = [];
let foodIngredientRelationships = [];

function renderNewFoodIngredientFields() {
  if (!newFoodIngredientsContainer) return;

  const editingFood = editingFoodId !== null
    ? vendorMenuItems.find(
        item => Number(item.id) === Number(editingFoodId)
      )
    : null;

  const selectedIngredients = editingFood
    ? selectedFoodRelationships
    : [];

  newFoodIngredientsContainer.innerHTML =
    vendorIngredients.map(ingredient => {
      const selected = selectedIngredients.find(
        item => String(item.id).trim().toUpperCase() ===
                String(ingredient.id).trim().toUpperCase()
      );

      return `
        <div class="new-food-ingredient-row">

          <label class="new-food-ingredient-label">
            <input
              type="checkbox"
              class="new-food-ingredient-checkbox"
              value="${ingredient.id}"
              ${selected ? 'checked' : ''}
            >
            <span>${escapeFoodHTML(ingredient.name)}</span>
          </label>

          <input
            type="number"
            class="new-food-ingredient-amount"
            data-ingredient-id="${ingredient.id}"
            min="0.001"
            step="0.001"
            placeholder="Amount (${ingredient.unit})"
            value="${selected ? selected.amount : ''}"
          >

        </div>
      `;
    }).join('');
}


renderNewFoodIngredientFields();

addFoodButton?.addEventListener('click', () => {
  if (!addFoodForm.hidden) {
    addFoodForm.hidden = true;
    return;
  }

  editingFoodId = null;
  addFoodForm.reset();
  renderNewFoodIngredientFields();
  addFoodForm.hidden = false;
});

cancelAddFood?.addEventListener('click', () => {
  editingFoodId = null;
  addFoodForm.reset();
  renderNewFoodIngredientFields();
  addFoodForm.hidden = true;
});
async function compressFoodImage(file) {
  if (!file.type.startsWith('image/')) {
    throw new Error('Invalid image file.');
  }

  const imageUrl = URL.createObjectURL(file);

  try {
    const image = new Image();

    await new Promise((resolve, reject) => {
      image.onload = resolve;
      image.onerror = reject;
      image.src = imageUrl;
    });

    const maxSize = 600;

    const scale = Math.min(
      1,
      maxSize / Math.max(image.width, image.height)
    );

    const canvas = document.createElement('canvas');

    canvas.width = Math.round(image.width * scale);
    canvas.height = Math.round(image.height * scale);

    const context = canvas.getContext('2d');

    context.drawImage(
      image,
      0,
      0,
      canvas.width,
      canvas.height
    );

    return canvas.toDataURL('image/jpeg', 0.75);

  } finally {
    URL.revokeObjectURL(imageUrl);
  }
}
// Submit new food item
addFoodForm?.addEventListener('submit', async event => {
  event.preventDefault();

  const name = document.getElementById('new-food-name').value.trim();
  const category = document.getElementById('new-food-category').value;
  const price = Number(document.getElementById('new-food-price').value);
  const description = document.getElementById('new-food-description').value.trim();

  const imageFile = document.getElementById('new-food-image').files[0];

  if (!name || !category || !description ||
      !Number.isFinite(price) || price <= 0) {
    alert('Please enter valid food information.');
    return;
  }

  // Collect selected ingredients
  const selectedCheckboxes = [
    ...document.querySelectorAll('.new-food-ingredient-checkbox:checked')
  ];

  if (selectedCheckboxes.length === 0) {
    alert('Please select at least one ingredient.');
    return;
  }

  const ingredients = selectedCheckboxes.map(checkbox => {
    
    const ingredientId = checkbox.value;

    const amountInput = document.querySelector(
      `.new-food-ingredient-amount[data-ingredient-id="${ingredientId}"]`
    );

    return {
      id: ingredientId,
      amount: Number(amountInput.value)
    };
  });

  if (ingredients.some(item =>
    !Number.isFinite(item.amount) || item.amount <= 0
  )) {
    alert('Please enter a valid usage amount for every selected ingredient.');
    return;
  }
 

  // Read and compress uploaded image
  let imageData = '';

  if (imageFile) {
    try {
      imageData = await compressFoodImage(imageFile);
    } catch (error) {
      alert('Unable to process the selected image.');
      return;
    }
  }

  const deletedIds = JSON.parse(
  localStorage.getItem(DELETED_MENU_ITEMS_KEY) || '[]'
);

const allUsedIds = [
  ...defaultVendorMenuItems.map(item => Number(item.id)),
  ...vendorMenuItems.map(item => Number(item.id)),
  ...(Array.isArray(deletedIds) ? deletedIds.map(Number) : [])
];

const newId = Math.max(...allUsedIds, 0) + 1;

  const existingFood = editingFoodId !== null
  ? vendorMenuItems.find(
      item => Number(item.id) === Number(editingFoodId)
    )
  : null;

  console.log('Dropdown value:', document.getElementById('new-food-availability').value);
  
const newFood = {
  id: editingFoodId !== null ? editingFoodId : newId,
  name,
  foodId: editingFoodId !== null
    ? existingFood?.foodId
    : `F${String(newId).padStart(3, '0')}`,
  description,
  price,
  category,
  image: imageData || existingFood?.image || '',
  ingredients,
  sheet: existingFood?.sheet || 'expanded',

  manualAvailable:
    document.getElementById('new-food-availability').value === 'true',

  stockAvailable: existingFood?.stockAvailable ?? true,

  available:
    (document.getElementById('new-food-availability').value === 'true') &&
    (existingFood?.stockAvailable ?? true)
};

if (editingFoodId !== null) {
  try {
    const response = await fetch('http://localhost:8080/api/foods', {
      method: 'PUT',
      headers: {
        'Content-Type': 'application/json'
      },
      body: JSON.stringify({
      foodId: newFood.foodId,
      name: newFood.name,
      description: newFood.description,
      category: newFood.category,
      price: newFood.price,
      available: newFood.available,
      manualAvailable: newFood.manualAvailable,
      stockAvailable: newFood.stockAvailable
    })
    });

    if (!response.ok) {
      const errorMessage = await response.text();
      throw new Error(errorMessage);
    }

    if (editingFoodId === null) {
      console.log('Food ID:', newFood.foodId);
      console.log('Editing Food ID:', editingFoodId);
      console.log('Selected ingredients:', ingredients);
      for (const ingredient of ingredients) {
       const relationshipResponse = await fetch(
        `${API_BASE_URL}/food-ingredients`,
          {
            method: 'POST',
            headers: {
              'Content-Type': 'application/json'
            },
            body: JSON.stringify({
              foodId: newFood.foodId,
              ingredientId: ingredient.id,
              quantityRequired: ingredient.amount
            })
          }
        );

        if (!relationshipResponse.ok) {
          throw new Error(await relationshipResponse.text());
        }
      }
    }

  } catch (error) {
    console.error(error);
    alert('Unable to update food in backend.');
    return;
  }
}

if (editingFoodId !== null) {
  const index = vendorMenuItems.findIndex(
    item => Number(item.id) === Number(editingFoodId)
  );

  if (index !== -1) {
    vendorMenuItems[index] = newFood;
  }
} else {
  vendorMenuItems.push(newFood);
}

 try {
  saveVendorMenuItems();

  const url = editingFoodId !== null
  ? `${API_BASE_URL}/foods?foodId=${encodeURIComponent(newFood.foodId)}`
  : `${API_BASE_URL}/foods`;
  
  const response = await fetch(url, {
    method: editingFoodId !== null ? 'PUT' : 'POST',
    headers: {
      'Content-Type': 'application/json'
    },
    body: JSON.stringify({
      foodId: newFood.foodId,
      name: newFood.name,
      description: newFood.description,
      category: newFood.category,
      price: newFood.price,
      available: newFood.available,
      manualAvailable: newFood.manualAvailable,
      stockAvailable: newFood.stockAvailable
    })
  });

  if (!response.ok) {
    throw new Error(await response.text());
  }

  console.log('Food ID:', newFood.foodId);
  console.log('Selected ingredients:', ingredients);

  for (let i = 0; i < ingredients.length; i++) {
    const ingredient = ingredients[i];

   const relationshipResponse = await fetch(
      `${API_BASE_URL}/food-ingredients`,
      {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify({
          foodId: newFood.foodId,
          ingredientId: ingredient.id,
          quantityRequired: ingredient.amount,
          replaceExisting: i === 0 ? 'true' : 'false'
        })
      }
    );

    if (!relationshipResponse.ok) {
      throw new Error(await relationshipResponse.text());
    }
  }
  
} catch (error) {
  if (editingFoodId !== null) {
    const index = vendorMenuItems.findIndex(
      item => Number(item.id) === Number(editingFoodId)
    );

    if (index !== -1 && existingFood) {
      vendorMenuItems[index] = existingFood;
    }
  } else {
    vendorMenuItems.pop();
  }

  alert('Unable to save this food item. Please use a smaller image.');
  return;
}

  renderVendorMenuItems();
  updateFoodAvailability();
  updateIngredientUsedIn();

const wasEditing = editingFoodId !== null;

editingFoodId = null;

addFoodForm.reset();
renderNewFoodIngredientFields();
addFoodForm.hidden = true;

alert(
  wasEditing
    ? `${name} has been updated successfully.`
    : `${name} has been added successfully.`
);
});
/* =========================
   Display Food Items
========================= */

const foodItemsList = document.getElementById('food-items-list');

function renderVendorMenuItems() {
  if (!foodItemsList) return;

  foodItemsList.innerHTML = vendorMenuItems.map(item => `
    <article class="vendor-food-card" data-food-id="${item.id}">

      <div class="vendor-food-image" role="img"
     aria-label="${escapeFoodHTML(item.name)}">

  ${item.image
    ? `<img
         src="${escapeFoodHTML(item.image)}"
         alt="${escapeFoodHTML(item.name)}"
         style="width:100%; height:100%; object-fit:cover;"
       >`
    : `<div
         class="food-image--${escapeFoodHTML(item.sheet || 'expanded')}"
         style="background-position:${escapeFoodHTML(item.position || '0% 0%')}; width:100%; height:100%;"
       ></div>`
  }

</div>

      <div class="vendor-food-info">

        <div class="vendor-food-top">
          <span class="vendor-food-category">
            ${escapeFoodHTML(item.category)}
          </span>

          <span class="menu-availability ${item.available ? 'available' : 'unavailable'}">
            ${item.available ? 'Available' : 'Unavailable'}
          </span>
        </div>

        <h3>${escapeFoodHTML(item.name)}</h3>

        <p>${escapeFoodHTML(item.description)}</p>

        <div class="vendor-food-footer">
  <strong>RM ${Number(item.price).toFixed(2)}</strong>
  <span>Food ID: #${item.id}</span>
</div>
<button
  class="edit-food-button"
  type="button"
  data-food-id="${item.id}"
>
  Edit Item
</button>

<button
  class="delete-food-button"
  type="button"
  data-food-id="${item.id}"
>
  Delete Item
</button>
      </div>
    </article>
  `).join('');
}
// Delete Food Item
foodItemsList?.addEventListener('click', async event => {
  const editButton = event.target.closest('.edit-food-button');

if (editButton) {
  const foodId = Number(editButton.dataset.foodId);

  const food = vendorMenuItems.find(
    item => Number(item.id) === foodId
  );

  if (!food) return;
  editingFoodId = foodId;

  try {
    const response = await fetch(
      `${API_BASE_URL}/food-ingredients`
    );

    if (!response.ok) {
      throw new Error('Failed to load food ingredients');
    }

    const relationships = await response.json();

    selectedFoodRelationships = relationships
      .filter(item => item.foodId === food.foodId)
      .map(item => ({
        id: item.ingredientId,
        amount: item.quantityRequired
      }));

      console.log('Editing food:', food.foodId);
      console.log('Full food object:', food);
console.log('Selected relationships:', selectedFoodRelationships);
console.log('Available ingredients:', vendorIngredients);

  } catch (error) {
    console.error(error);
    alert('Unable to load food ingredients from Java backend.');
    return;
  }

  renderNewFoodIngredientFields();
  document.getElementById('new-food-name').value = food.name;
  document.getElementById('new-food-category').value = food.category;
  document.getElementById('new-food-price').value = food.price;
  document.getElementById('new-food-description').value = food.description;
  document.getElementById('new-food-availability').value = String(food.available ?? true);

  const form = document.getElementById('add-food-form');
  form.hidden = false;

  form.scrollIntoView({
    behavior: 'smooth',
    block: 'center'
  });

  return;
}
  const button = event.target.closest('.delete-food-button');

  if (!button) return;

  const foodId = Number(button.dataset.foodId);

  const food = vendorMenuItems.find(
    item => Number(item.id) === foodId
  );

  if (!food) return;

  const confirmed = confirm(
    `Are you sure you want to delete ${food.name}?`
  );

  console.log('CONFIRMATION RESULT:', confirmed);

if (!confirmed) return;

try{
  const response = await fetch(
    `${API_BASE_URL}/foods?foodId=${encodeURIComponent(food.foodId)}`,
    {
      method: 'DELETE'
    }
  );

    if (!response.ok) {
      throw new Error(await response.text());
    }

  } catch (error) {
    alert('Unable to delete food from Java backend: ' + error.message);
    return;
  }

  // Remove food from current menu
  vendorMenuItems = vendorMenuItems.filter(
    item => Number(item.id) !== foodId
  );

  // Save deleted food ID
  let deletedIds = [];

  try {
    deletedIds = JSON.parse(
      localStorage.getItem(DELETED_MENU_ITEMS_KEY) || '[]'
    );

    if (!Array.isArray(deletedIds)) {
      deletedIds = [];
    }
  } catch (error) {
    deletedIds = [];
  }

  if (!deletedIds.includes(foodId)) {
    deletedIds.push(foodId);
  }

  localStorage.setItem(
    DELETED_MENU_ITEMS_KEY,
    JSON.stringify(deletedIds)
  );

    // Save updated food menu
  saveVendorMenuItems();

  // Refresh food cards and ingredient availability
  renderVendorMenuItems();
  updateFoodAvailability();

  // Remove ingredients that are no longer used by any food
removeUnusedIngredients();

  alert(`${food.name} has been deleted.`);
});
renderVendorMenuItems();
/* =========================
   Vendor Ingredient Inventory
========================= */



/* Shared Ingredient Inventory */

const INVENTORY_STORAGE_KEY = 'smartbiteIngredients';



/* Toggle Add Ingredient Form */

const addIngredientButton = document.querySelector(
  '.add-ingredient-button'
);

const addIngredientSection = document.getElementById(
  'add-ingredient-section'
);

const closeIngredientFormButton = document.getElementById(
  'close-ingredient-form'
);

// Open form
addIngredientButton?.addEventListener('click', () => {
  addIngredientSection.hidden = false;
});

// Close form
closeIngredientFormButton?.addEventListener('click', () => {
  addIngredientSection.hidden = true;
});

/* Add New Ingredient */

const addIngredientForm = document.getElementById(
  'add-ingredient-form'
);

addIngredientForm?.addEventListener('submit', async event => {
  event.preventDefault();

  const name = document.getElementById(
    'new-ingredient-name'
  ).value.trim();

  const quantity = Number(document.getElementById(
    'new-ingredient-quantity'
  ).value);

  const unit = document.getElementById(
    'new-ingredient-unit'
  ).value.trim();

  const reorderLevel = Number(document.getElementById(
    'new-ingredient-reorder'
  ).value);

  const usedIn = document.getElementById(
    'new-ingredient-used-in'
  ).value.trim() || 'Not assigned';

  if (
    !name ||
    !unit ||
    !Number.isFinite(quantity) ||
    quantity < 0 ||
    !Number.isFinite(reorderLevel) ||
    reorderLevel < 0
  ) {
    alert('Please enter valid ingredient information.');
    return;
  }

  const duplicate = vendorIngredients.some(
  item =>
    typeof item.name === 'string' &&
    item.name.toLowerCase() === name.toLowerCase()
);
  if (duplicate) {
    alert('This ingredient already exists.');
    return;
  }

  const newId = 'I' + String(
    Math.max(
      0,
      ...vendorIngredients.map(item =>
        Number(String(item.id).replace('I', ''))
      )
    ) + 1
  ).padStart(3, '0');

  const newIngredient = {
    id: newId,
    name,
    quantity,
    unit,
    reorderLevel,
    usedIn
  };

  try {
    const response = await fetch(
      `${API_BASE_URL}/ingredients`,
      {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify({
          ingredientId: newId,
          name,
          quantity,
          unit,
          reorderLevel
        })
      }
    );

    if (!response.ok) {
      throw new Error(await response.text());
    }

  } catch (error) {
    console.error('Unable to add ingredient:', error);
    alert('Unable to save ingredient to Java backend.');
    return;
  }

  vendorIngredients.push(newIngredient);

  localStorage.setItem(
    INVENTORY_STORAGE_KEY,
    JSON.stringify(vendorIngredients)
  );

  renderIngredientInventory();
  renderNewFoodIngredientFields();

  addIngredientForm.reset();

addIngredientSection.hidden = true;

alert(`${name} has been added successfully.`);
});
/* Food Ingredient Requirements */

const foodIngredientRequirements = {
  1: ['I010', 'I012'], // Nasi Lemak: Rice, Eggs
  2: ['I010', 'I011'], // Chicken Rice: Rice, Chicken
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


function getFoodIngredientIds(foodId) {
  const food = vendorMenuItems.find(
    item => Number(item.id) === Number(foodId)
  );

  // Get the actual backend food ID, e.g. F001
  const backendFoodId = food?.foodId ||
    (String(foodId).startsWith('F')
      ? String(foodId)
      : `F${String(foodId).padStart(3, '0')}`);

  // Read ingredient relationships from the Java backend
  if (Array.isArray(foodIngredientRelationships)) {
    return foodIngredientRelationships
      .filter(item => item.foodId === backendFoodId)
      .map(item => item.ingredientId);
  }

  return [];
}



function updateFoodAvailability() {
  vendorMenuItems.forEach((item) => {

    const requiredIngredients = foodIngredientRelationships.filter(
      relationship => relationship.foodId === item.foodId
    );

    const isAvailable = requiredIngredients.every(relationship => {
      const ingredient = vendorIngredients.find(
        item => item.id === relationship.ingredientId
      );

      return ingredient &&
        ingredient.quantity >= relationship.quantityRequired;
    });

    item.stockAvailable = isAvailable;

    item.available =
      (item.manualAvailable ?? true) && item.stockAvailable;

    const foodCard = document.querySelector(
      `.vendor-food-card[data-food-id="${item.id}"]`
    );

    if (!foodCard) return;

    const statusBadge = foodCard.querySelector('.menu-availability');

    if (!statusBadge) return;

    statusBadge.textContent = item.available
      ? 'Available'
      : 'Unavailable';

    statusBadge.className = `menu-availability ${
      item.available ? 'available' : 'unavailable'
    }`;
  });

  saveVendorMenuItems();
}
/* Automatically Update Ingredient Used In */


/* Automatically Update Ingredient Used In */

function updateIngredientUsedIn() {
  vendorIngredients.forEach(ingredient => {
    const ingredientId = String(ingredient.id).startsWith('I')
      ? String(ingredient.id)
      : `I${String(ingredient.id).padStart(3, '0')}`;

    const usedFoods = vendorMenuItems
      .filter(food =>
        getFoodIngredientIds(food.id).includes(ingredientId)
      )
      .map(food => food.name);

    ingredient.usedIn =
      [...new Set(usedFoods)].join(', ') || 'Not assigned';
  });

  localStorage.setItem(
    INVENTORY_STORAGE_KEY,
    JSON.stringify(vendorIngredients)
  );

  renderIngredientInventory();
}
// Remove ingredients that are no longer used by any food
// Remove ingredients that are no longer used by any food
function removeUnusedIngredients() {

  const usedIngredientIds = new Set(
    vendorMenuItems.flatMap(food =>
      getFoodIngredientIds(food.id)
    )
  );

  // Remove unused ingredients without reassigning the const array
  for (let i = vendorIngredients.length - 1; i >= 0; i--) {
    if (!usedIngredientIds.has(Number(vendorIngredients[i].id))) {
      vendorIngredients.splice(i, 1);
    }
  }

  // Update ingredient usage
  updateIngredientUsedIn();

  // Refresh ingredient inventory and food form
  renderIngredientInventory();
  renderNewFoodIngredientFields();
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


/* =========================
   Shared Ingredient Inventory
========================= */

// Restore saved ingredients, including newly added ones.

function restoreIngredientStock() {
  try {
    const savedIngredients = JSON.parse(
      localStorage.getItem(INVENTORY_STORAGE_KEY) || '[]'
    );

    if (!Array.isArray(savedIngredients)) return;

    savedIngredients.forEach(saved => {
      const oldIdMap = {
        '1': 'I001',
        '2': 'I002',
        '3': 'I003'
      };

      const ingredientId =
        oldIdMap[String(saved.id)] || String(saved.id);

      const ingredient = vendorIngredients.find(
        item => String(item.id) === ingredientId
      );

      if (ingredient) {
        const quantity = Number(saved.quantity);

        if (Number.isFinite(quantity) && quantity >= 0) {
          if (Number.isFinite(quantity) && quantity >= 0) {
            // Backend will provide the latest quantity.
          }
        }
      }
    });

  } catch (error) {
    console.error('Unable to restore ingredient stock:', error);
  }
}


restoreIngredientStock();

// Remove invalid ingredients without a valid name
const originalIngredientCount = vendorIngredients.length;

for (let i = vendorIngredients.length - 1; i >= 0; i--) {
  if (
    !vendorIngredients[i] ||
    typeof vendorIngredients[i].name !== 'string' ||
    !vendorIngredients[i].name.trim()
  ) {
    vendorIngredients.splice(i, 1);
  }
}

// Save cleaned ingredient inventory
if (vendorIngredients.length !== originalIngredientCount) {
  localStorage.setItem(
    INVENTORY_STORAGE_KEY,
    JSON.stringify(vendorIngredients)
  );
}


async function loadFoodsFromBackend() {
  try {
    const response = await fetch(
      `${API_BASE_URL}/foods`
    );

    if (!response.ok) {
      throw new Error('Failed to load foods');
    }

    const foods = await response.json();

    const updatedFoods = foods.map(food => {
      const existing = vendorMenuItems.find(
        item => item.foodId === food.foodId
      );

      return {
        ...(existing || {}),
        id: existing?.id ?? Number(food.foodId.replace('F', '')),
        foodId: food.foodId,
        name: food.name,
        description: food.description,
        category: food.category,
        price: food.price,
        available: food.available,
        manualAvailable: food.manualAvailable,
        stockAvailable: food.stockAvailable
      };
    });

    vendorMenuItems.splice(
      0,
      vendorMenuItems.length,
      ...updatedFoods
    );

    renderVendorMenuItems();

    window.dispatchEvent(
      new CustomEvent('smartbite:foods-loaded')
    );

    console.log('Foods loaded from Java backend');

  } catch (error) {
    console.error('Unable to load foods:', error);

    alert('Unable to load food items from the Java backend.');
  }
}

loadIngredientsFromBackend();
loadFoodsFromBackend();

async function loadIngredientsFromBackend() {
  try {
    const response = await fetch(
      `${API_BASE_URL}/ingredients`
    );

    if (!response.ok) {
      throw new Error('Failed to load ingredients');
    }

    const ingredients = await response.json();

    // Replace frontend inventory with backend inventory
    const updatedIngredients = ingredients.map(item => {
      const existing = vendorIngredients.find(
        ingredient => ingredient.id === item.ingredientId
      );

      return {
        ...(existing || {}),
        id: item.ingredientId,
        name: item.name,
        quantity: item.quantity,
        unit: item.unit,
        reorderLevel: item.reorderLevel
      };
    });

    vendorIngredients.splice(
      0,
      vendorIngredients.length,
      ...updatedIngredients
    );

    // Synchronise localStorage with Java backend
    localStorage.setItem(
      INVENTORY_STORAGE_KEY,
      JSON.stringify(vendorIngredients)
    );

    renderIngredientInventory();
    renderNewFoodIngredientFields();

    // Load food-ingredient relationships
    const relationshipResponse = await fetch(
      `${API_BASE_URL}/food-ingredients`
    );

    if (!relationshipResponse.ok) {
      throw new Error('Failed to load food-ingredient relationships');
    }

    foodIngredientRelationships = await relationshipResponse.json();

    // Reload food availability from Java Backend.
    // Backend recalculates availability after ingredient stock changes.
    await loadFoodsFromBackend();

    updateIngredientUsedIn();

    console.log('Ingredients loaded from Java backend');

    } catch (error) {
    console.error('Unable to load ingredients:', error);

    alert(
      'Unable to connect to the Java backend. ' +
      'Inventory changes are unavailable until the backend reconnects.'
    );
  }
}

// Automatically refresh ingredient inventory when a student places an order
window.addEventListener('storage', (event) => {
  if (event.key === 'smartbiteInventoryRefresh') {
    console.log('New order detected. Refreshing ingredient inventory...');

    loadIngredientsFromBackend();
  }
});


loadIngredientsFromBackend();


// Refresh ingredient checkboxes so newly added ingredients are included.
renderNewFoodIngredientFields();

let editingIngredientId = null;
// Render Ingredient Inventory

function renderIngredientInventory() {
  if (!inventoryList) return;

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
          ${vendorIngredients.map(ingredient => {
            const status = getInventoryStatus(ingredient);
            const isEditing = editingIngredientId === ingredient.id;

            return `
              <tr>
                <td><strong>${ingredient.name}</strong></td>

                <td>
                  ${
                    isEditing
                      ? `
                        <div class="stock-edit-field">
                          <input
                            class="stock-edit-input"
                            type="number"
                            min="0"
                            step="0.1"
                            value="${ingredient.quantity}"
                            data-stock-input="${ingredient.id}"
                          >
                          <span class="stock-edit-unit">${ingredient.unit}</span>
                        </div>
                      `
                      : `${Number(ingredient.quantity.toFixed(2))} ${ingredient.unit}`
                  }
                </td>

                <td>${ingredient.reorderLevel} ${ingredient.unit}</td>
                <td>${ingredient.usedIn}</td>

                <td>
                  <span class="inventory-status ${status.className}">
                    ${status.label}
                  </span>
                </td>

                <td>
                  <div class="inventory-action-buttons">
                    ${
                      isEditing
                        ? `
                          <button
                            class="save-stock-button"
                            type="button"
                            data-ingredient-id="${ingredient.id}"
                          >
                            Save
                          </button>

                          <button
                            class="cancel-stock-button"
                            type="button"
                          >
                            Cancel
                          </button>
                        `
                        : `
                          <button
                            class="edit-stock-button"
                            type="button"
                            data-ingredient-id="${ingredient.id}"
                          >
                            Edit Stock
                          </button>
                        `
                    }

                    <button
                      class="delete-ingredient-button"
                      type="button"
                      data-ingredient-id="${ingredient.id}"
                    >
                      Delete
                    </button>
                  </div>
                </td>
              </tr>
            `;
          }).join('')}
        </tbody>
      </table>
    </div>
  `;
}


// Initial rendering
renderIngredientInventory();
updateIngredientUsedIn();


/* Edit and Delete Ingredient */
if (inventoryList) {
  

inventoryList.addEventListener('click', async event => {
  const button = event.target.closest(
    '.edit-stock-button, .save-stock-button, .cancel-stock-button, .delete-ingredient-button'
  );

  if (!button) return;

  // Cancel editing
    if (button.classList.contains('cancel-stock-button')) {
      editingIngredientId = null;
      renderIngredientInventory();
      return;
    }

  const ingredientId = String(button.dataset.ingredientId);

  const ingredientIndex = vendorIngredients.findIndex(
    item => String(item.id) === ingredientId
  );

  if (ingredientIndex === -1) return;

  const ingredient = vendorIngredients[ingredientIndex];

  // Edit Ingredient Stock
  if (button.classList.contains('edit-stock-button')) {
    editingIngredientId = ingredient.id;
    renderIngredientInventory();
    return;
  }

  // Save Ingredient Stock
  if (button.classList.contains('save-stock-button')) {
    const input = inventoryList.querySelector(
      `[data-stock-input="${ingredientId}"]`
    );

    if (!input) return;

    const value = input.value.trim();
    const newQuantity = Number(value);

    if (
      value === '' ||
      !Number.isFinite(newQuantity) ||
      newQuantity < 0
    ) {
      input.setCustomValidity('Enter a valid quantity.');
      input.reportValidity();
      return;
    }

    try {
      const response = await fetch(
      `${API_BASE_URL}/ingredients`,
      {
          method: 'PUT',
          headers: {
            'Content-Type': 'application/json'
          },
          body: JSON.stringify({
            ingredientId: String(ingredient.id),
            quantity: newQuantity
          })
        }
      );

      if (!response.ok) {
        throw new Error(await response.text());
      }

      await loadIngredientsFromBackend();

      editingIngredientId = null;
      renderIngredientInventory();
      updateFoodAvailability();

      alert(`${ingredient.name} stock updated successfully.`);

    } catch (error) {
      console.error('Unable to update stock:', error);
      alert('Unable to update stock in Java backend.');
    }

    return;
  }

  // Delete Ingredient
  if (button.classList.contains('delete-ingredient-button')) {

    const usedFoods = vendorMenuItems.filter(food =>
      getFoodIngredientIds(food.id).includes(ingredientId)
    );

    const confirmed = window.confirm(
      `Are you sure you want to delete ${ingredient.name}?\n\n` +
      `This action cannot be undone.`
    );

    if (!confirmed) return;

    try {
    const response = await fetch(
      `${API_BASE_URL}/ingredients?ingredientId=${encodeURIComponent(ingredientId)}`,
      {
        method: 'DELETE'
      }
    );

      if (!response.ok) {
        const error = await response.json();
        throw new Error(error.error || 'Unable to delete ingredient.');
      }

    } catch (error) {
      alert(error.message);
      return;
    }

    vendorIngredients.splice(ingredientIndex, 1);

    localStorage.setItem(
      INVENTORY_STORAGE_KEY,
      JSON.stringify(vendorIngredients)
    );

    renderIngredientInventory();
    renderNewFoodIngredientFields();
    updateFoodAvailability();

    alert(`${ingredient.name} has been deleted successfully.`);
    return;
  }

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

  return (
    order.status !== 'Cancelled' &&
    date &&
    sbDateKey(date) === dateString
  );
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
  const dateString =
    dailyReportDateInput?.value || getLocalDateString();

  const report = sbGetDailySalesData(dateString);

  console.log("Selected Report Date:", dateString);

  dailyFoodSales = report.foods;
  dailyHourlySales = report.hourly;
  dailyCategorySales = report.categories;

  renderDailyFoodSalesTable();

  if (!window.Chart) return;

  const hourlyCanvas = document.getElementById('hourly-sales-chart');
  const categoryCanvas = document.getElementById('category-sales-chart');

  if (!hourlyCanvas || !categoryCanvas) return;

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
  requestAnimationFrame(() => {
    renderDailyReportCharts();

    // Resize charts after the hidden tab becomes visible.
    dailyHourlyChart?.resize();
    dailyCategoryChart?.resize();
  });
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

        const report = sbGetDailySalesData(reportDate);

dailyFoodSales = report.foods;
dailyHourlySales = report.hourly;
dailyCategorySales = report.categories;

renderDailyFoodSalesTable();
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
  const ORDERS_STORAGE_KEY = 'smartbiteOrders';
  const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';
  let editingPromotionId = null;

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

  function convertToBackendTime(start) {
      const startTime = formatTime(start);
      const endTime = formatTime(start + SLOT_DURATION);

      function to24Hour(time) {
        const [clock, period] = time.split(' ');
        let [hours, minutes] = clock.split(':').map(Number);

        if (period === 'PM' && hours !== 12) {
          hours += 12;
        }

        if (period === 'AM' && hours === 12) {
          hours = 0;
        }

        return `${String(hours).padStart(2, '0')}:${String(minutes).padStart(2, '0')}`;
      }

      return `${to24Hour(startTime)}-${to24Hour(endTime)}`;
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
    let editingCapacityLabel = null;
    let backendPickupSlots = [];

    async function fetchBackendPickupSlots() {
    try {
      const response = await fetch(`${API_BASE_URL}/pickup-slots`);

      if (!response.ok) {
        throw new Error('Failed to fetch pickup slots');
      }

      backendPickupSlots = await response.json();

      renderCapacityTable();

    } catch (error) {
      console.error('Error fetching pickup slots:', error);
    }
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
      const backendSlot = backendPickupSlots.find(slot =>
        slot.date === selectedDate &&
        slot.time === convertToBackendTime(start)
      );

      const slot = backendSlot
        ? {
            maxOrders: backendSlot.capacity,
            bookedOrders: backendSlot.bookedOrders
          }
        : getSlotValues(daySlots, label);
      const remaining = Math.max(
        0,
        slot.maxOrders - slot.bookedOrders
      );

      const status = getStatus(
        slot.maxOrders,
        slot.bookedOrders
      );

      rows.push(`
        <tr
          data-slot-window="${label}"
          data-backend-slot-id="${backendSlot ? backendSlot.slotId : ''}"
        >
          <td>${label}</td>
          <td>
            ${
              editingCapacityLabel === label
                ? `<input
                    class="capacity-edit-input"
                    type="number"
                    min="${slot.bookedOrders}"
                    step="1"
                    value="${slot.maxOrders}"
                    data-capacity-input
                  >`
                : slot.maxOrders
            }
          </td>
          <td>${slot.bookedOrders}</td>
          <td>${remaining}</td>
          <td>
            <span class="capacity-status ${status.className}">
              ${status.label}
            </span>
          </td>
          <td>
             ${
              editingCapacityLabel === label
                ? `
                  <button class="save-capacity-button" type="button">
                    Save
                  </button>
                  <button class="cancel-capacity-button" type="button">
                    Cancel
                  </button>
                `
                : `
                  <button class="edit-capacity-button" type="button">
                    Edit Limit
                  </button>
                `
            }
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

   // Edit capacity inline
    tableBody.addEventListener('click', async (event) => {
      const button = event.target.closest('button');
      if (!button) return;

    const row = button.closest('tr');
    if (!row) return;

    const label = row.dataset.slotWindow;

    if (button.classList.contains('edit-capacity-button')) {
      editingCapacityLabel = label;
      renderCapacityTable();
      return;
    }

    if (button.classList.contains('cancel-capacity-button')) {
      editingCapacityLabel = null;
      renderCapacityTable();
      return;
    }

    if (button.classList.contains('save-capacity-button')) {
    const input = row.querySelector('[data-capacity-input]');
    const value = input.value.trim();
    const newLimit = Number(value);

    const selectedDate = dateInput.value;

    const backendSlot = backendPickupSlots.find(slot =>
      slot.slotId === row.dataset.backendSlotId &&
      slot.date === selectedDate
    );

    if (!backendSlot) {
      alert('This pickup slot is not configured in the Java backend.');
      return;
    }

    const current = {
      maxOrders: backendSlot.capacity,
      bookedOrders: backendSlot.bookedOrders
    };

    if (
      value === '' ||
      !Number.isInteger(newLimit) ||
      newLimit < 1
    ) {
      input.setCustomValidity('Enter a valid whole number greater than 0.');
      input.reportValidity();
      return;
    }

    if (newLimit < current.bookedOrders) {
      input.setCustomValidity(
        `Cannot set below ${current.bookedOrders} existing orders.`
      );
      input.reportValidity();
      return;
    }

    try {
      const response = await fetch(
        `${API_BASE_URL}/pickup-slot-capacity`,
        {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json'
          },
          body: JSON.stringify({
            slotId: backendSlot.slotId,
            capacity: newLimit
          })
        }
      );

      const result = await response.json();

      if (!response.ok) {
        alert(result.error || 'Unable to update pickup capacity.');
        return;
      }

      editingCapacityLabel = null;

      await fetchBackendPickupSlots();

      alert('Pickup capacity updated successfully!');

    } catch (error) {
      console.error('Error updating pickup capacity:', error);
      alert('Unable to connect to the Java backend.');
    }
    }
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

  fetchBackendPickupSlots();
  setInterval(fetchBackendPickupSlots, 5000);
})();

 
/* =========================
   SmartBite Staff Orders
========================= */

(() => {
  const STORAGE_KEY = 'smartbiteOrders';
  const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';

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



  // Load the authoritative order list from the Java backend.
  
async function refreshBackendOrders() {
  try {
    const response = await fetch(
      `${API_BASE_URL}/orders`,
      { cache: 'no-store' }
    );

    if (!response.ok) {
      throw new Error('Unable to retrieve backend orders.');
    }

    const backendOrders = await response.json();

    if (!Array.isArray(backendOrders)) {
      throw new Error('Invalid backend order response.');
    }

    const localOrders = loadOrders();

    // Do not erase locally saved orders if the backend
    // temporarily returns an empty list.
    if (backendOrders.length === 0 && localOrders.length > 0) {
      console.warn(
        'Backend returned no orders. Keeping locally saved orders.'
      );

      renderStaffOrders();
      renderSalesDashboard();
      return;
    }

    const mergedOrders = backendOrders.map(serverOrder => {

      const localOrder = localOrders.find(order =>
        String(order.orderId || order.id) ===
        String(serverOrder.orderId)
      );

      return {
        ...localOrder,
        ...serverOrder,

        id: serverOrder.orderId,

        customer: serverOrder.customer?.fullName
          ? serverOrder.customer
          : localOrder?.customer,

        queueNumber: localOrder?.queueNumber || '',

        createdAt:
          serverOrder.createdAt ||
          localOrder?.createdAt ||
          localOrder?.confirmedAt ||
          '',

        confirmedAt:
          serverOrder.createdAt ||
          localOrder?.confirmedAt ||
          localOrder?.createdAt ||
          '',

        pickup: {
          ...(localOrder?.pickup || {}),
          ...(serverOrder.pickup || {})
        },

        items: localOrder?.items?.length
          ? localOrder.items
          : serverOrder.items,

        inventoryDeducted: true,

        inventoryUsage: localOrder?.inventoryUsage || {}
      };
    });

    // Save backend orders using the correct Orders storage key.
    localStorage.setItem(
      STORAGE_KEY,
      JSON.stringify(mergedOrders)
    );

    renderStaffOrders();
    renderSalesDashboard();

    // Refresh Daily Sales Report using the latest backend orders.
    renderDailyReportCharts();

  } catch (error) {
    console.error(
      'Unable to refresh backend orders:',
      error
    );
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
  function getPeopleAhead(currentOrder, orders) {
    if (['Completed', 'Cancelled'].includes(currentOrder.status)) {
  return '—';
}
  const currentNumber = Number(
    String(currentOrder.queueNumber || '').replace('Q', '')
  );

  if (!currentNumber || !currentOrder.pickup?.date) {
    return '—';
  }

  return orders.filter(order => {
    // Only count orders with the same pickup date
    if (order.pickup?.date !== currentOrder.pickup.date) {
      return false;
    }

    // Do not count completed or cancelled orders
    if (['Completed', 'Cancelled'].includes(order.status)) {
      return false;
    }

    const otherNumber = Number(
      String(order.queueNumber || '').replace('Q', '')
    );

    // Count orders with smaller queue numbers
    return otherNumber > 0 && otherNumber < currentNumber;
  }).length;
}

  function renderStaffOrders() {
    const orders = loadOrders();

    if (orders.length === 0) {
      tableBody.innerHTML = `
        <tr>
          <td colspan="9">No orders received yet.</td>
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
            <td>${escapeHTML(order.queueNumber || '—')}</td>
            <td>${getPeopleAhead(order, orders)}</td>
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
    ${['Completed', 'Cancelled'].includes(status) ? 'disabled' : ''}
  >

    ${statuses.map((option) => `
      <option
        value="${option}"
        ${option === status ? 'selected' : ''}
        ${option === 'Cancelled' && status !== 'Pending' ? 'disabled' : ''}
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

function getFoodIngredientUsage(foodId) {
  const food = vendorMenuItems.find(
    item => Number(item.id) === Number(foodId)
  );

  // Use the ingredient usage saved with newly added food
  if (food && Array.isArray(food.ingredients)) {
    return Object.fromEntries(
      food.ingredients.map(ingredient => [
        getNumericIngredientId(ingredient.id),
        Number(ingredient.amount)
      ])
    );
  }

  // Keep the original usage mapping for existing food items
  return FOOD_INGREDIENT_USAGE[Number(foodId)] || {};
}
const INVENTORY_KEY = 'smartbiteIngredients';
const CAPACITY_KEY = 'smartbitePickupCapacity';

function getNumericIngredientId(id) {
  const match = String(id).trim().match(/^I?0*(\d+)$/i);
  return match ? Number(match[1]) : Number(id);
}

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
      ? saved.map(item => [
          getNumericIngredientId(item.id),
          Number(item.quantity)
        ])
      : []
  );

  return vendorIngredients.map(item => {
    const numericId = getNumericIngredientId(item.id);

    return {
      ...item,
      quantity: savedMap.has(numericId) &&
        Number.isFinite(savedMap.get(numericId)) &&
        savedMap.get(numericId) >= 0
          ? savedMap.get(numericId)
          : item.quantity
    };
  });
}


async function saveCurrentInventory(inventory) {
  try {
    for (const updated of inventory) {
      const response = await fetch(
        `${API_BASE_URL}/ingredients`,
        {
          method: 'PUT',
          headers: {
            'Content-Type': 'application/json'
          },
          body: JSON.stringify({
            ingredientId: `I${String(getNumericIngredientId(updated.id)).padStart(3, '0')}`,
            quantity: Number(updated.quantity)
          })
        }
      );

      if (!response.ok) {
        throw new Error(await response.text());
      }
    }

    await loadIngredientsFromBackend();

    console.log('Ingredient stock saved to Java backend');

  } catch (error) {
    console.error('Unable to save ingredient stock:', error);
    alert('Unable to save stock to backend. Please check the Java server.');
  }
}


function calculateOrderIngredientUsage(order) {
  const usage = {};

  (order.items || []).forEach(item => {
    const itemUsage = getFoodIngredientUsage(item.id);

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
      item => getNumericIngredientId(item.id) === getNumericIngredientId(id)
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
      item => getNumericIngredientId(item.id) === getNumericIngredientId(id)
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
      item => getNumericIngredientId(item.id) === getNumericIngredientId(id)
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

async function cancelBackendOrder(order) {

  const staffUser = JSON.parse(
        localStorage.getItem('smartbiteStaffUser') || 'null'
      );

  const response = await fetch(
    `${API_BASE_URL}/orders/cancel`,
    {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json'
      },

      body: JSON.stringify({
        orderId: order.orderId || order.id,
        requesterId: staffUser?.userId || ''
      })
    }
  );

  const result = await response.json();

  if (!response.ok || !result.success) {
    throw new Error(
      result.message || 'Unable to cancel order in backend.'
    );
  }

  return result;
}


async function updateBackendOrderStatus(orderId, status) {

  const response = await fetch(`${API_BASE_URL}/orders`, {
    method: 'PUT',

    headers: {
      'Content-Type': 'application/json'
    },

    body: JSON.stringify({
      orderId: orderId,
      status: status
    })
  });

  const result = await response.json();

  if (!response.ok || !result.success) {
    throw new Error(
      result.message || 'Unable to update backend order status.'
    );
  }

  return result;
}



// Change order status
tableBody.addEventListener('change', async (event) => {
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

  if (
  newStatus === 'Cancelled' &&
  order.status !== 'Pending'
) {
  renderStaffOrders();
  alert('Only pending orders can be cancelled.');
  return;
}

  const statusOrder = {
  Pending: 0,
  Confirmed: 1,
  Preparing: 2,
  'Ready for Pickup': 3,
  Completed: 4
};

if (
  newStatus !== 'Cancelled' &&
  statusOrder[newStatus] < statusOrder[order.status]
) {
  renderStaffOrders();
  alert('Order status cannot move backwards.');
  return;
}

// Cancel order
if (newStatus === 'Cancelled') {
  const confirmCancel = window.confirm(
    `Cancel order #${orderId}? Pickup capacity will be released and deducted inventory will be restored.`
  );

  if (!confirmCancel) {
    renderStaffOrders();
    return;
  }

  // Cancel in the backend first.
  try {
    await cancelBackendOrder(order);
  } catch (error) {
    console.error('Order cancellation failed:', error);

    renderStaffOrders();

    alert(
      `Unable to cancel order.\n${error.message}`
    );

    return;
  }

  // Restore inventory only after backend cancellation succeeds.
}


  // Save every non-cancellation status change to Java first.
  if (newStatus !== 'Cancelled') {
  try {
    await updateBackendOrderStatus(orderId, newStatus);
  } catch (error) {
    console.error('Backend status update failed:', error);

    renderStaffOrders();

    alert(
      `Unable to update order status.\n${error.message}`
    );

    return;
  }
}

// Backend handles inventory deduction.
order.status = newStatus;

// Save the updated order.
order.statusUpdatedAt = new Date().toISOString();

localStorage.setItem(
  STORAGE_KEY,
  JSON.stringify(orders)
);

// Refresh the Staff Orders display.
renderStaffOrders();
renderSalesDashboard();

// Close the order status change event listener.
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
  Number(item.lineTotal) ||
  (Number(item.price) + addOn) * Number(item.quantity || 0);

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
  <h3>Order Status</h3>
  <p>${escapeHTML(order.status || 'Pending')}</p>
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
  <p>Pay at Counter</p>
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

  // Initial display using existing local data.
renderStaffOrders();

// Retrieve the latest backend orders.
refreshBackendOrders();

// Refresh backend orders every 5 seconds.
setInterval(refreshBackendOrders, 5000);

  // Refresh when another tab updates orders
  window.addEventListener('storage', (event) => {
  if (event.key === STORAGE_KEY) {
    refreshBackendOrders();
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
    renderSalesDashboard();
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
  const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';

  let editingPromotionId = null;

  const recommendationGrid = document.getElementById(
    'discount-recommendation-grid'
  );

  const activeList = document.getElementById(
    'active-promotions-list'
  );

  if (!recommendationGrid || !activeList) return;

  let recommendations = [];
  let savingPromotions = false;
  let recommendationRequestId = 0;

  function getPromotionFoodIds(promotion) {
    const ids = Array.isArray(promotion.itemIds)
      ? promotion.itemIds
      : String(promotion.itemIds || '').split(',');
    return ids.filter(Boolean).map(foodIdFromMenuId);
  }

  function promotionFromBackend(promo) {
    return {
      ...promo,
      itemId: promo.itemId ? menuIdFromFoodId(promo.itemId) : undefined,
      itemIds: getPromotionFoodIds(promo).map(menuIdFromFoodId)
    };
  }

  function getPromotionCategory(type) {
    const categories = {
      item: 'Food Discount',
      bundle: 'Bundle Deal',
      order: 'Order Discount',
      fixed: 'Order Discount'
    };

    return categories[type] || 'Other Promotion';
  }

  function generateNextPromotionId() {
  const promotions = getAllPromotions();

  let highestNumber = 0;

  promotions.forEach(promo => {
    const match = String(promo.id).match(/^D(\d+)$/i);

    if (match) {
      highestNumber = Math.max(
        highestNumber,
        Number(match[1])
      );
    }
  });

  return `D${String(highestNumber + 1).padStart(3, '0')}`;
}

  function getAllPromotions() {
  try {
    const data = JSON.parse(
      localStorage.getItem(PROMO_KEY) || '[]'
    );

    return Array.isArray(data)
      ? data.map(promo => ({
          ...promo,
          id: String(promo.id)
        }))
      : [];
  } catch (error) {
    console.error('Unable to load promotions:', error);
    return [];
  }
}

function getActivePromotions() {
  return getAllPromotions().filter(
    promo => promo.active === true
  );
}

  function getPromotionFoodId(promotion) {
    const candidates = [
      promotion.itemId,
      promotion.foodId,
      promotion.itemIds
    ];

    for (const candidate of candidates) {
      if (candidate === null || candidate === undefined) {
        continue;
      }

      const rawId = String(candidate).trim().toUpperCase();

      if (!rawId) continue;

      if (rawId === 'ALL') {
        return 'ALL';
      }

      // Use the first food ID if itemIds contains multiple IDs
      const firstId = rawId.split(',')[0].trim();

      return String(foodIdFromMenuId(firstId) || '').toUpperCase();
    }

    return '';
  }

  function menuIdFromFoodId(id) {
    const food = vendorMenuItems.find(item =>
      String(item.foodId).toUpperCase() === String(id).toUpperCase() ||
      String(item.id) === String(id)
    );

    return food ? food.id : id;
  }

  function foodIdFromMenuId(menuId) {
    if (menuId === null || menuId === undefined || menuId === '') {
      return '';
    }

    const value = String(menuId).trim();

    // Keep the All Foods option
    if (value.toUpperCase() === 'ALL') {
      return 'ALL';
    }

    // Already a backend food ID, such as F001
    if (/^F\d+$/i.test(value)) {
      return value.toUpperCase();
    }

    // Convert frontend menu ID into backend food ID
    const menuItem = vendorMenuItems.find(item =>
      String(item.id) === value ||
      String(item.foodId).toUpperCase() === value.toUpperCase()
    );

    return menuItem?.foodId
      ? String(menuItem.foodId).toUpperCase()
      : value;
  }

async function loadAIRecommendations() {
  const requestId = ++recommendationRequestId;

  recommendationGrid.innerHTML =
    '<p>Generating AI promotion recommendations...</p>';

  try {

    const response = await fetch(
      `${API_BASE_URL}/ai/promotions`
    );

    if (!response.ok) {
      throw new Error(
        `AI promotion request failed: ${response.status}`
      );
    }

    const result = await response.json();

    if (!result.success ||
        !Array.isArray(result.promotions)) {

      throw new Error(
        result.error || 'Unable to generate AI promotions.'
      );
    }

    if (requestId !== recommendationRequestId) return;

    recommendations = result.promotions.map(item => {

      
const rawType = String(item.discountType || '').toLowerCase();
const type = rawType === 'order' ? 'percentage' : rawType;

const discountValue = Number(item.discountValue);
const minSpend = Number(item.minSpend ?? 0);

const validValue =
    Number.isFinite(discountValue) &&
    discountValue > 0 &&
    Number.isFinite(minSpend) &&
    minSpend >= 0;

const normalizeFoodName = name =>
    String(name || '')
        .normalize('NFD')
        .replace(/[\u0300-\u036f]/g, '')
        .toLowerCase()
        .replace(/[^a-z0-9]/g, '');

const targetNames = type === 'bundle'
    ? String(item.targetFood || '')
        .split(/\s*\+\s*/)
        .map(name => name.trim())
    : [String(item.targetFood || '').trim()];

const matchedFoods = targetNames.map(name => {
    if (!name || name.toUpperCase() === 'ALL') {
        return null;
    }

    const normalizedName = normalizeFoodName(name);

    // First: exact normalized food-name match.
    let match = vendorMenuItems.find(food =>
        normalizeFoodName(food.name) === normalizedName
    );

    // Second: allow a recommendation containing the actual menu name.
    if (!match && normalizedName.length >= 4) {
        match = vendorMenuItems.find(food => {
            const menuName = normalizeFoodName(food.name);
            return menuName.length >= 4 &&
                (normalizedName.includes(menuName) ||
                 menuName.includes(normalizedName));
        });
    }

    return match || null;
});

const isAllFoods =
    targetNames.length === 1 &&
    targetNames[0].toUpperCase() === 'ALL';

const id = `ai-${type}-${matchedFoods.map(food =>
    food?.foodId || 'ALL'
).join('-')}-${discountValue}-${minSpend}`;

let promotion = null;

// 1. Individual food discount, including All Foods.
if (
    type === 'item' &&
    (matchedFoods[0] || isAllFoods) &&
    validValue &&
    discountValue <= 100
) {
    promotion = {
        id,
        name: item.title || 'AI Food Discount',
        type: 'item',
        itemId: isAllFoods ? 'ALL' : matchedFoods[0].foodId,
        percent: discountValue,
        minSpend,
        active: false
    };
}

// 2. Bundle discount.
else if (
    type === 'bundle' &&
    matchedFoods.length === 2 &&
    matchedFoods.every(Boolean) &&
    new Set(matchedFoods.map(food => food.foodId)).size === 2 &&
    validValue
) {
    const originalPrice = matchedFoods.reduce(
        (total, food) => total + Number(food.price || 0),
        0
    );

    const bundlePrice = originalPrice - discountValue;

    if (
        originalPrice > 0 &&
        bundlePrice > 0 &&
        bundlePrice < originalPrice
    ) {
        promotion = {
            id,
            name: item.title || 'AI Bundle Deal',
            type: 'bundle',
            itemIds: matchedFoods.map(food => food.foodId),
            bundlePrice,
            percent: 0,
            minSpend: 0,
            active: false
        };
    }
}

// 3. Order-wide percentage discount.
else if (
    type === 'percentage' &&
    validValue &&
    discountValue <= 100
) {
    promotion = {
        id,
        name: item.title || 'AI Order Discount',
        type: 'order',
        itemId: 'ALL',
        percent: discountValue,
        minSpend,
        maxDiscount: 0,
        active: false
    };
}

if (!promotion) {
    console.warn(
        'Invalid AI promotion recommendation:',
        item,
        'Matched foods:',
        matchedFoods
    );
}


      return {
        id,
        title: item.title || 'AI Promotion',
        category: item.tag || 'AI Recommendation',
        offer: item.badge || '',
        description: item.description || '',
        suggestion: item.suggestion || 'Apply this promotion to boost stall conversion and average order value.',
        promotion
      };
    });

    renderPromotions();

    console.log(
      'AI recommendations loaded:',
      recommendations
    );

  } catch (error) {
    if (requestId !== recommendationRequestId) return;

    console.error(
      'Unable to load AI recommendations:',
      error
    );

    recommendationGrid.innerHTML =
      '<p>Unable to connect to AI recommendations. Check the Java backend and Gemini API key, then refresh.</p>';
  }
}


  async function savePromotions(promotions) {
    if (savingPromotions) return false;
    savingPromotions = true;
    const normalized = promotions.map(promo => ({
      ...promo,

      type: promo.type === 'percentage'
        ? 'order'
        : promo.type,

      itemId: promo.itemId !== undefined &&
          promo.itemId !== null
        ? (
            String(promo.itemId).toUpperCase() === 'ALL'
              ? 'ALL'
              : foodIdFromMenuId(promo.itemId)
          )
        : '',

      itemIds: Array.isArray(promo.itemIds)
        ? promo.itemIds.map(foodIdFromMenuId).join(',')
        : (promo.itemIds || ''),

      percent: promo.type === 'fixed'
        ? 0
        : Number(promo.percent ?? promo.value ?? 0),

      amount: promo.type === 'fixed'
        ? Number(promo.amount ?? promo.value ?? promo.percent ?? 0)
        : 0,
      bundlePrice: Number(promo.bundlePrice || 0),
      minSpend: Number(promo.minSpend || 0),
      maxDiscount: Number(promo.maxDiscount || 0),

      startDate: promo.startDate || '',
      endDate: promo.endDate || '',

      active: promo.active === true
    }));

    try {
      const response = await fetch(`${API_BASE_URL}/promotions`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ promotions: normalized })
      });
      if (!response.ok) {
        const errorText = await response.text();
        throw new Error('Unable to save promotions: ' + errorText);
      }

      localStorage.setItem(
        PROMO_KEY,
        JSON.stringify(normalized.map(promotionFromBackend))
      );

      window.dispatchEvent(
        new CustomEvent('smartbite:promotions-updated')
      );
      return true;
    } catch (error) {
      console.error(error);
      alert(
        'Unable to save promotions to backend. Please check the Java server.'
      );
      return false;
    } finally {
      savingPromotions = false;
    }
  }

  function renderPromotions() {
    const allPromotions = getAllPromotions();

    const activePromotions = allPromotions.filter(
      promo => promo.active === true
    );

    // Recommendation Card
    recommendationGrid.innerHTML = recommendations.map(item => {
      const active = activePromotions.some(
        promo => String(promo.id) === String(item.id)
      );

      return `
        <article class="discount-recommendation-card">

          <div class="promotion-badge-row">
            <span class="promotion-category-label">
              ${escapeFoodHTML(item.category || getPromotionCategory(item.type))}
            </span>

            <span class="discount-offer-label">
              ${escapeFoodHTML(item.offer || '')}
            </span>
          </div>

          <h3>${escapeFoodHTML(item.title)}</h3>

          <p>${escapeFoodHTML(item.description || '')}</p>

          <div class="ai-promo-suggestion">
            <strong>AI Suggestion</strong>
            <span>${escapeFoodHTML(item.suggestion)}</span>
          </div>

          <div class="promotion-action-buttons">
            <button
              type="button"
              class="${active ? 'recommendation-active-button' : 'recommendation-activate-button'}"
              data-toggle-promo="${item.id}"
            >
              ${active ? '✓ Active · Deactivate' : 'Activate Discount'}
            </button>
          </div>

        </article>
      `;
    }).join('');



      // Show only custom promotions.
      // AI recommendations remain in their own section.
      const customPromotions = allPromotions.filter(
        promo => !recommendations.some(
          item => String(item.id) === String(promo.id)
        )
      );

      
    // Display Custom Promotions using the same card layout as AI Recommendations
    activeList.innerHTML = customPromotions.length
      ? customPromotions.map(promo => {
          let offer = '';

          if (promo.type === 'bundle') {
            offer = `RM ${Number(promo.bundlePrice || 0).toFixed(2)}`;
          } else if (promo.type === 'fixed') {
            offer = `RM ${Number(promo.amount || 0).toFixed(2)} OFF`;
          } else {
            offer = `${Number(promo.percent || 0)}% OFF`;
          }

          const selectedFoodId = getPromotionFoodId(promo);

          const selectedFood = vendorMenuItems.find(food =>
            String(food.foodId).toUpperCase() === selectedFoodId
          );

          const appliesTo = promo.type === 'bundle'
            ? getPromotionFoodIds(promo).map(id =>
                vendorMenuItems.find(food => String(food.foodId).toUpperCase() === id)?.name || id
              ).join(' + ')
            : promo.type !== 'item' || selectedFoodId === 'ALL'
              ? 'All Foods'
              : selectedFood?.name || promo.foodName || 'Food not found';

          return `
            <article class="discount-recommendation-card">

              <div class="promotion-badge-row">
                <span class="promotion-category-label">
                  ${escapeFoodHTML(promo.category || getPromotionCategory(promo.type))}
                </span>

                <span class="discount-offer-label">
                  ${offer}
                </span>
              </div>

              <h3>${escapeFoodHTML(promo.name)}</h3>

              <p>
                Apply for: <strong>${escapeFoodHTML(appliesTo)}</strong>
              </p>

              <p class="custom-promo-minimum">
                Minimum Spend: RM ${Number(promo.minSpend ?? 0).toFixed(2)}
              </p>

              <div class="promotion-action-buttons">

                <button
                  type="button"
                  class="promotion-edit-button"
                  data-edit-promo="${promo.id}"
                >
                  Edit
                </button>

                <button
                  type="button"
                  class="${promo.active ? 'recommendation-active-button' : 'recommendation-activate-button'}"
                  data-toggle-active-promo="${promo.id}"
                >
                  ${promo.active ? '✓ Active · Deactivate' : 'Activate'}
                </button>

                <button
                  type="button"
                  class="promotion-delete-button"
                  data-delete-promo="${promo.id}"
                >
                  Delete
                </button>

              </div>

            </article>
          `;
        }).join('')
      : '<p>No custom promotions created yet.</p>';
      }

  // Activate / Deactivate Recommended Promotions
  recommendationGrid.addEventListener('click', async event => {

    const button = event.target.closest('[data-toggle-promo]');

    if (!button || savingPromotions) return;

    const promoId = button.dataset.togglePromo;
    const promotions = getAllPromotions();

    const existing = promotions.find(
      promo => promo.id === promoId
    );

    if (existing) {
      existing.active = !existing.active;

    } else {
      const recommendation = recommendations.find(
        item => item.id === promoId
      );

      if (!recommendation) return;
      if (!recommendation.promotion) {
        alert('This recommendation does not have a valid discount for your menu. Please refresh the AI recommendations.');
        return;
      }

      promotions.push({
        ...recommendation.promotion,
        id: String(recommendation.promotion.id),
        active: true
      });
    }

    button.disabled = true;
    await savePromotions(promotions);
    button.disabled = false;
    renderPromotions();

  });


// Edit / Activate / Deactivate Promotions
activeList.addEventListener('click', async event => {
  if (savingPromotions) return;
  console.log('Promotion list click detected');

  const editButton = event.target.closest('[data-edit-promo]');
  const toggleButton = event.target.closest('[data-toggle-active-promo]');
  const deleteButton = event.target.closest('[data-delete-promo]');

  const promotions = getAllPromotions();

  // Delete Custom Promotion
  if (deleteButton) {
    const promoId = deleteButton.dataset.deletePromo;

    const isRecommendation = recommendations.some(
      item => String(item.id) === String(promoId)
    );

    if (isRecommendation) return;

    const confirmed = confirm(
      'Are you sure you want to delete this custom promotion?'
    );

    if (!confirmed) return;

    const updatedPromotions = promotions.filter(
      promo => String(promo.id) !== String(promoId)
    );

    if (!await savePromotions(updatedPromotions)) return;
    renderPromotions();

    return;
  }

  // Load an existing promotion into the custom promotion form
  if (editButton) {
    console.log('Edit button detected:', editButton.dataset.editPromo);

    const promoId = editButton.dataset.editPromo;

    const promotion = promotions.find(
      promo => String(promo.id) === String(promoId)
    );

    if (!promotion) return;

    editingPromotionId = String(promotion.id);

    const savedType = String(promotion.type || '').toLowerCase();

    const type = ['order', 'percentage'].includes(savedType)
      ? 'percentage'
      : ['item', 'bundle'].includes(savedType)
        ? savedType
        : '';

    setCustomPromoCategory(promotion.category || getPromotionCategory(promotion.type));

    document.getElementById('custom-promo-name').value =
      promotion.name || '';

    customPromoType.value = type;

    document.getElementById('custom-promo-value').value = type === 'bundle'
      ? promotion.bundlePrice ?? ''
      : promotion.percent ?? promotion.value ?? '';

    document.getElementById('custom-promo-minimum').value = promotion.minSpend ?? 0;

    // Rebuild the dropdown after setting the promotion type.
    populateCustomPromotionFoodOptions();

    if (type === 'bundle') {
      const ids = getPromotionFoodIds(promotion);
      customPromoFood.value = ids[0] || '';
      customPromoSecondFood.value = ids[1] || '';
    } else if (type === 'item') {
      customPromoFood.value = getPromotionFoodId(promotion);
    }
    updateCustomPromoFoodField();

    document.getElementById('custom-promo-start').value =
      promotion.startDate || '';

    document.getElementById('custom-promo-end').value =
      promotion.endDate || '';

    document.getElementById('custom-promo-submit').textContent =
      'Save Changes';

    document.getElementById('custom-promo-cancel').hidden = false;

    document.querySelector('.custom-promotion-section')
      ?.scrollIntoView({
        behavior: 'smooth',
        block: 'start'
      });

    return;
  }

  // Activate / Deactivate
  if (toggleButton) {
    const promoId = toggleButton.dataset.toggleActivePromo;

    const promotion = promotions.find(
      promo => String(promo.id) === String(promoId)
    );

    if (!promotion) return;

    promotion.active = !promotion.active;

    toggleButton.disabled = true;
    await savePromotions(promotions);
    toggleButton.disabled = false;
    renderPromotions();
  }
});


// Save inline promotion form
activeList.addEventListener('submit', event => {

  const form = event.target.closest('[data-promotion-form]');

  if (!form) return;

  event.preventDefault();

  const promoId = form.dataset.promotionForm;

  const promotions = getAllPromotions();

  const promotion = promotions.find(
    promo => promo.id === promoId
  );

  if (!promotion) return;

  const formData = new FormData(form);

  const name = formData.get('name').trim();

  if (!name) {
    return;
  }

  promotion.name = name;

  if (promotion.type === 'item') {

    const itemId = formData.get('itemId').trim().toUpperCase();
    const percent = Number(formData.get('percent'));

    if (!/^F\d+$/.test(itemId) ||
        !Number.isFinite(percent) ||
        percent <= 0 ||
        percent > 100) {
      return;
    }

    promotion.itemId = menuIdFromFoodId(itemId);
    promotion.percent = percent;

  } else if (promotion.type === 'bundle') {

    const itemIds = formData.get('itemIds')
      .split(',')
      .map(id => id.trim().toUpperCase())
      .filter(Boolean);

    const bundlePrice = Number(formData.get('bundlePrice'));

    if (
      itemIds.length === 0 ||
      itemIds.some(id => !/^F\d+$/.test(id)) ||
      !Number.isFinite(bundlePrice) ||
      bundlePrice <= 0
    ) {
      return;
    }

    promotion.itemIds = itemIds.map(menuIdFromFoodId);
    promotion.bundlePrice = bundlePrice;

  } else {

    const percent = Number(formData.get('percent'));
    const minSpend = Number(formData.get('minSpend'));

    if (
      !Number.isFinite(percent) ||
      percent <= 0 ||
      percent > 100 ||
      !Number.isFinite(minSpend) ||
      minSpend < 0
    ) {
      return;
    }

    promotion.percent = percent;
    promotion.minSpend = minSpend;
  }

  savePromotions(promotions);

  editingPromotionId = null;
  renderPromotions();

});

  // Refresh when promotions change in another tab
  window.addEventListener('storage', event => {
    if (event.key === PROMO_KEY) {
      renderPromotions();
    }
  });
  window.addEventListener('smartbite:promotions-updated', () => {
  renderPromotions();
});


function populateCustomPromotionFoodOptions() {
  for (const foodSelect of [customPromoFood, customPromoSecondFood]) {
    if (!foodSelect) continue;
    const previousValue = foodSelect.value;
    foodSelect.innerHTML = '<option value="">Select a food item</option>';

    if (foodSelect === customPromoFood) {
      const option = document.createElement('option');
      option.value = 'ALL';
      option.textContent = 'All Foods';
      foodSelect.appendChild(option);
    }

    vendorMenuItems.forEach(food => {
      if (!food.foodId || !food.name) return;
      const option = document.createElement('option');
      option.value = String(food.foodId).toUpperCase();
      option.textContent = `${food.name} (${food.foodId})`;
      foodSelect.appendChild(option);
    });

    foodSelect.value = previousValue;
  }

  updateCustomPromoFoodField();
}

window.addEventListener('smartbite:foods-loaded', () => {
  populateCustomPromotionFoodOptions();
});


const customPromoType = document.getElementById(
  'custom-promo-type'
);

const customPromoFoodGroup = document.getElementById(
  'custom-promo-food-group'
);

const customPromoFood = document.getElementById(
  'custom-promo-food'
);
const customPromoSecondFood = document.getElementById('custom-promo-second-food');
const customPromoSecondFoodGroup = document.getElementById('custom-promo-second-food-group');
const customPromoCategory = document.getElementById('custom-promo-category');
const customPromoCategoryName = document.getElementById('custom-promo-category-name');

function updateCustomPromoCategoryField() {
  const isCustom = customPromoCategory.value === 'custom';
  customPromoCategoryName.hidden = !isCustom;
  customPromoCategoryName.disabled = !isCustom;
  customPromoCategoryName.required = isCustom;
}

function setCustomPromoCategory(category) {
  const known = Array.from(customPromoCategory.options).some(option =>
    option.value === category && option.value !== 'custom'
  );
  customPromoCategory.value = known ? category : 'custom';
  customPromoCategoryName.value = known ? '' : category;
  updateCustomPromoCategoryField();
}

function updateCustomPromoFoodField() {
  const type = customPromoType.value;
  const isOrderDiscount = type === 'percentage';
  const isBundle = type === 'bundle';
  const needsFood = type === 'item' || isBundle;

  customPromoFoodGroup.hidden = !type;
  customPromoFood.disabled = !needsFood;
  customPromoFood.required = needsFood;
  customPromoSecondFoodGroup.hidden = !isBundle;
  customPromoSecondFood.disabled = !isBundle;
  customPromoSecondFood.required = isBundle;
  const minimumInput = document.getElementById('custom-promo-minimum');
  minimumInput.disabled = isBundle;
  minimumInput.placeholder = isBundle ? 'Not required for bundles' : 'Optional';
  document.querySelector('label[for="custom-promo-food"]').textContent =
    isBundle ? 'First Food' : 'Select Food';

  const allOption = Array.from(customPromoFood.options).find(option => option.value === 'ALL');
  if (allOption) {
    allOption.hidden = isBundle;
    allOption.disabled = isBundle;
  }

  if (isOrderDiscount) {
    customPromoFood.value = 'ALL';
  } else if (customPromoFood.value === 'ALL' && type !== 'item') {
    customPromoFood.value = '';
  }

  // Keep the second selector openable without rebuilding its options on focus.
  if (isBundle && customPromoSecondFood.value === customPromoFood.value) {
    customPromoSecondFood.value = '';
  }
  for (const option of customPromoSecondFood.options) {
    option.disabled = Boolean(option.value) && option.value === customPromoFood.value;
  }
  updateCustomPromoValueLabel();
}

function updateCustomPromoValueLabel() {
  const valueLabel = document.querySelector(
    'label[for="custom-promo-value"]'
  );

  if (!valueLabel || !customPromoType) return;

  const labels = {
    item: 'Food Discount Percentage (%)',
    percentage: 'Order Discount Percentage (%)',
    bundle: 'Bundle Price (RM)'
  };
  const valueInput = document.getElementById('custom-promo-value');
  valueLabel.textContent = labels[customPromoType.value] || 'Discount Value';
  if (['item', 'percentage'].includes(customPromoType.value)) {
    valueInput.max = '100';
  } else {
    valueInput.removeAttribute('max');
  }
  valueInput.placeholder = customPromoType.value === 'bundle' ? 'Total price for both foods' : 'e.g. 10';
}

customPromoType.addEventListener('change', () => {
  const standardCategories = ['Food Discount', 'Bundle Deal', 'Order Discount'];
  if (!customPromoCategory.value || standardCategories.includes(customPromoCategory.value)) {
    const categories = { item: 'Food Discount', bundle: 'Bundle Deal', percentage: 'Order Discount' };
    customPromoCategory.value = categories[customPromoType.value] || '';
    updateCustomPromoCategoryField();
  }
  updateCustomPromoFoodField();
});
customPromoCategory.addEventListener('change', () => {
  updateCustomPromoCategoryField();
  const rules = { 'Food Discount': 'item', 'Bundle Deal': 'bundle', 'Order Discount': 'percentage' };
  if (rules[customPromoCategory.value]) {
    customPromoType.value = rules[customPromoCategory.value];
    updateCustomPromoFoodField();
  }
});
customPromoFood.addEventListener('change', updateCustomPromoFoodField);
populateCustomPromotionFoodOptions();
updateCustomPromoCategoryField();

  // Create Custom Promotion
  const customPromotionForm = document.getElementById(
    'custom-promotion-form'
  );

  customPromotionForm?.addEventListener('submit', async event => {
    event.preventDefault();
    if (savingPromotions) return;

    const category = customPromoCategory.value === 'custom'
      ? customPromoCategoryName.value.trim()
      : customPromoCategory.value;

    const name = document.getElementById(
      'custom-promo-name'
    ).value.trim();

    const type = customPromoType.value;

    const value = Number(
      document.getElementById('custom-promo-value').value
    );

    const minimum = type === 'bundle' ? 0 : Number(
      document.getElementById('custom-promo-minimum').value || 0
    );

    const startDate = document.getElementById(
      'custom-promo-start'
    ).value;

    const endDate = document.getElementById(
      'custom-promo-end'
    ).value;

    const selectedFoodId = ['item', 'bundle'].includes(type)
      ? customPromoFood.value.trim().toUpperCase()
      : '';
    const secondFoodId = type === 'bundle'
      ? customPromoSecondFood.value.trim().toUpperCase()
      : '';

    if (!['percentage', 'item', 'bundle'].includes(type)) {
      alert('Please choose a discount rule.');
      return;
    }

    if (!category || !name || !Number.isFinite(value) || value <= 0) {
      alert('Please complete all required promotion details.');
      return;
    }

    if (type !== 'bundle' && value > 100) {
      alert('Percentage discount cannot exceed 100%.');
      return;
    }

    if (!Number.isFinite(minimum) || minimum < 0) {
      alert('Minimum spending cannot be negative.');
      return;
    }

    if ((startDate && !endDate) || (!startDate && endDate)) {
      alert('Please provide both the start date and end date.');
      return;
    }

    if (startDate && endDate && endDate < startDate) {
      alert('End date cannot be before start date.');
      return;
    }

    if (
      ['item', 'bundle'].includes(type) &&
      !(type === 'item' && selectedFoodId === 'ALL') &&
      !vendorMenuItems.some(food => String(food.foodId).toUpperCase() === selectedFoodId)
    ) {
      alert('Please select a valid food item.');
      return;
    }

    if (type === 'bundle') {
      const secondFood = vendorMenuItems.find(food =>
        String(food.foodId).toUpperCase() === secondFoodId
      );
      if (!secondFood || selectedFoodId === secondFoodId) {
        alert('Please select two different food items for the bundle.');
        return;
      }
      const firstFood = vendorMenuItems.find(food =>
        String(food.foodId).toUpperCase() === selectedFoodId
      );
      const originalPrice = Number(firstFood.price) + Number(secondFood.price);
      if (value >= originalPrice) {
        alert('Bundle price must be less than the combined regular price of both foods.');
        return;
      }
    }

    const promotions = getAllPromotions();

    const existingPromotion = editingPromotionId
      ? promotions.find(
          promo => String(promo.id) === String(editingPromotionId)
        )
      : null;

    const promotion = {
      ...(existingPromotion || {}),

      id: existingPromotion
        ? existingPromotion.id
        : generateNextPromotionId(),

      name,
      category,

      type: type === 'percentage'
        ? 'order'
        : type,

      value,

      percent: type === 'bundle' ? 0 : value,
      amount: 0,
      itemIds: type === 'bundle' ? [selectedFoodId, secondFoodId] : [],
      bundlePrice: type === 'bundle' ? value : 0,

      itemId: type === 'item'
        ? selectedFoodId
        : '',

      minSpend: minimum,

      startDate: startDate,
      endDate: endDate,

      active: existingPromotion
        ? existingPromotion.active
        : true,

      custom: true
    };

    if (existingPromotion) {
      Object.assign(existingPromotion, promotion);
    } else {
      promotions.push(promotion);
    }

    const submitButton = document.getElementById('custom-promo-submit');
    submitButton.disabled = true;
    const saved = await savePromotions(promotions);
    submitButton.disabled = false;
    if (!saved) return;

    editingPromotionId = null;

    customPromotionForm.reset();

    updateCustomPromoFoodField();
    updateCustomPromoCategoryField();

    document.getElementById('custom-promo-submit').textContent =
      '+ Create Promotion';

    document.getElementById('custom-promo-cancel').hidden = true;

    renderPromotions();

    alert(
      existingPromotion
        ? 'Promotion updated successfully!'
        : 'Promotion created successfully!'
    );
  });


document.getElementById('custom-promo-cancel')
  ?.addEventListener('click', () => {
    editingPromotionId = null;

    customPromotionForm.reset();

    updateCustomPromoFoodField();
    updateCustomPromoCategoryField();

    document.getElementById('custom-promo-submit').textContent =
      '+ Create Promotion';

    document.getElementById('custom-promo-cancel').hidden = true;
  });

  // Load the authoritative promotion list from the Java backend.
  fetch(`${API_BASE_URL}/promotions`)
    .then(response => {
      if (!response.ok) throw new Error('Unable to load promotions.');
      return response.json();
    })
    .then(promotions => {
      const savedPromotions = getAllPromotions();
      const frontendPromotions = promotions.map(promo => promotionFromBackend({
        ...savedPromotions.find(saved => String(saved.id) === String(promo.id)),
        ...promo
      }));
      localStorage.setItem(PROMO_KEY, JSON.stringify(frontendPromotions));
      renderPromotions();
    })
    .catch(error => console.error('Unable to load backend promotions:', error));

  renderPromotions();
  document.getElementById('run-smart-promo-btn')?.addEventListener('click', async event => {
    const button = event.currentTarget;
    button.disabled = true;
    button.textContent = '⏳ Generating Promotions...';
    try {
      await loadAIRecommendations();
    } finally {
      button.textContent = '✦ Refresh Smart Recommendations';
      button.disabled = false;
    }
  });
  // Load AI recommendations after the menu is available.
  window.addEventListener('smartbite:foods-loaded', loadAIRecommendations);
  if (Array.isArray(vendorMenuItems) && vendorMenuItems.length > 0) {
    loadAIRecommendations();
  }
})();

// Staff Sidebar Toggle
const sidebar = document.getElementById('staff-sidebar');
const sidebarToggle = document.getElementById('sidebar-toggle');

sidebarToggle?.addEventListener('click', () => {
  sidebar.classList.toggle('open');

  const isOpen = sidebar.classList.contains('open');

  sidebarToggle.setAttribute('aria-expanded', isOpen);
  sidebarToggle.textContent = isOpen ? '✕' : '☰';
});

// Close menu after selecting a navigation link
sidebar?.querySelectorAll('.sidebar-content a').forEach(link => {
  link.addEventListener('click', () => {
    sidebar.classList.remove('open');
    sidebarToggle.textContent = '☰';
    sidebarToggle.setAttribute('aria-expanded', 'false');
  });
});
