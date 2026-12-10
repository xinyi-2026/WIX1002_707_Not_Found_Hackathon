

/* =========================
   SmartBite Shared AI Assistant
   Frontend Demo + Backend Ready
========================= */

const AI_CONFIG = {
  apiUrl: `${import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api'}/ai/chat`,
  demoMode: false
};

const AI_STORAGE = {
  menu: 'smartbiteVendorMenuItems',
  ingredients: 'smartbiteIngredients',
  promotions: 'smartbiteActivePromotions',
  orders: 'smartbiteOrders',
  user: 'smartbiteStudentUser'
};

/* =========================
   Storage Helpers
========================= */

function aiReadJSON(key, fallback = []) {
  try {
    const value = JSON.parse(localStorage.getItem(key) || 'null');
    return value ?? fallback;
  } catch (error) {
    console.error(`AI: Unable to read ${key}`, error);
    return fallback;
  }
}

function aiGetUser() {
  return aiReadJSON(AI_STORAGE.user, null);
}


function aiGetMenu() {
  if (typeof window.smartbiteGetStaffMenu === 'function') {
    const staffMenu = window.smartbiteGetStaffMenu();
    return Array.isArray(staffMenu) ? staffMenu : [];
  }

  const savedMenu = aiReadJSON(AI_STORAGE.menu, []);
  return Array.isArray(savedMenu) ? savedMenu : [];
}

function aiGetInventory() {
  const inventory = aiReadJSON(AI_STORAGE.ingredients, []);
  return Array.isArray(inventory) ? inventory : [];
}

function aiGetPromotions() {
  const promotions = aiReadJSON(AI_STORAGE.promotions, []);
  return Array.isArray(promotions) ? promotions : [];
}

function aiGetOrders() {
  const orders = aiReadJSON(AI_STORAGE.orders, []);
  return Array.isArray(orders) ? orders : [];
}

/* Check whether a food item is available */
function aiIsFoodAvailable(food, inventory) {
  if (!food) return false;

  // Respect explicit availability settings
  if (
    food.available === false ||
    food.isAvailable === false ||
    food.status?.toLowerCase() === 'unavailable' ||
    food.status?.toLowerCase() === 'out of stock'
  ) {
    return false;
  }

  const ingredients = food.ingredients;

  if (!ingredients || !inventory.length) {
    return true;
  }

  let ingredientNames = [];

  if (Array.isArray(ingredients)) {
    ingredientNames = ingredients.map(ingredient => {
      if (typeof ingredient === 'string') return ingredient;
      return ingredient?.name || '';
    });
  } else if (typeof ingredients === 'string') {
    ingredientNames = ingredients.split(',').map(name => name.trim());
  }

  for (const ingredientName of ingredientNames) {
    if (!ingredientName) continue;

    const stockItem = inventory.find(item =>
      String(item.name || '').trim().toLowerCase() ===
      String(ingredientName).trim().toLowerCase()
    );

    if (stockItem && Number(stockItem.quantity) <= 0) {
      return false;
    }
  }

  return true;
}

/* Get active promotions */
function aiGetActivePromotions() {
  return aiGetPromotions().filter(promo =>
    promo.active !== false &&
    promo.isActive !== false &&
    String(promo.status || '').toLowerCase() !== 'inactive'
  );
}




function aiGetCustomerOrders() {
  const user = aiGetUser();

  if (!user?.email) return [];

  return aiGetOrders().filter(order =>
    String(order.customer?.email || '').toLowerCase() ===
    String(user.email).toLowerCase()
  );
}

function aiMoney(value) {
  return `RM ${Number(value || 0).toFixed(2)}`;
}

/* =========================
   Customer Data Context
========================= */


function getCustomerAIContext() {
  const menu = aiGetMenu();
  const inventory = aiGetInventory();
  const promotions = aiGetActivePromotions();
  const orders = aiGetCustomerOrders();

  return {
    menu: menu.map(item => ({
      id: item.id,
      name: item.name,
      category: item.category,
      price: item.price,
      description: item.description,
      ingredients: item.ingredients,
      available: aiIsFoodAvailable(item, inventory)
    })),

    inventory: inventory.map(item => ({
      name: item.name,
      quantity: item.quantity,
      unit: item.unit
    })),

    promotions: promotions.map(promo => ({
      name: promo.name,
      description: promo.description,
      discount: promo.discount,
      code: promo.code
    })),

    orders: orders.map(order => ({
      orderId: order.orderId || order.id,
      status: order.status,
      total: order.total,
      pickup: order.pickup,
      items: order.items
    }))
  };
}


/* =========================
   Staff Data Context
========================= */


function getStaffAIContext() {
  const orders = aiGetOrders();
  const inventory = aiGetInventory();
  const menu = aiGetMenu();
  const promotions = aiGetActivePromotions();

  const completedOrders = orders.filter(
    order => order.status === 'Completed'
  );

  const totalRevenue = completedOrders.reduce(
    (total, order) => total + Number(order.total || 0),
    0
  );

  return {
    summary: {
      totalOrders: orders.length,

      pendingOrders: orders.filter(
        order => ['Pending', 'Confirmed'].includes(order.status)
      ).length,

      preparingOrders: orders.filter(
        order => order.status === 'Preparing'
      ).length,

      completedOrders: completedOrders.length,

      totalRevenue
    },

    orders: orders.map(order => ({
      orderId: order.orderId || order.id,
      status: order.status,
      total: order.total,
      pickup: order.pickup,
      items: order.items
    })),

    inventory,

    menu: menu.map(item => ({
      id: item.id,
      name: item.name,
      category: item.category,
      price: item.price,
      available: aiIsFoodAvailable(item, inventory)
    })),

    promotions: promotions.map(promo => ({
      name: promo. name,
      description: promo.description,
     discount: promo.discount,
     code: promo.code
    }))
  };
}


/* =========================
   Customer Demo Responses
========================= */


function getCustomerAIResponse(message) {
  const question = message.toLowerCase();
  const context = getCustomerAIContext();

  if (
    question.includes('promotion') ||
    question.includes('discount')
  ) {
    if (!context.promotions.length) {
      return 'There are currently no active promotions. Please visit the Food Menu for available food items.';
    }

    return 'Here are our current promotions:\n' +
      context.promotions.map(promo =>
        `• ${promo.name || 'Promotion'}`
      ).join('\n');
  }

  if (
    question.includes('order') ||
    question.includes('status')
  ) {
    if (!context.orders.length) {
      return 'No order records were found for your account. Once you place an order, you can track it under My Orders.';
    }

    return 'Here are your recent orders:\n' +
      context.orders.slice(0, 5).map(order =>
        `• #${order.orderId} — ${order.status || 'Pending'} — ${aiMoney(order.total)}`
      ).join('\n');
  }

  if (
    question.includes('menu') ||
    question.includes('food') ||
    question.includes('recommend') ||
    question.includes('available')
  ) {
    const availableItems = context.menu.filter(
      item => item.available
    );

    if (!availableItems.length) {
      return 'There are currently no available food items to recommend. Please check the Food Menu again later.';
    }

    return 'Here are some currently available food items:\n' +
      availableItems.slice(0, 8).map(item =>
        `• ${item.name} — ${aiMoney(item.price)}`
      ).join('\n') +
      '\n\nWould you like recommendations from a specific food category?';
  }

  if (question.includes('pickup')) {
    return 'You can select your preferred date and available time slot on the Pickup Time page. Your pickup details will be available under Order Confirmation and My Orders.';
  }

  return 'Hello! I am your SmartBite Customer Assistant. I can help you explore available food items, check promotions, view your orders, and understand the pickup process.';
}


/* =========================
   Staff Demo Responses
========================= */


function getStaffAIResponse(message) {
  const question = message.toLowerCase();
  const context = getStaffAIContext();

  if (
    question.includes('revenue') ||
    question.includes('sales')
  ) {
    return [
      'SmartBite Sales Overview',
      `Total Orders: ${context.summary.totalOrders}`,
      `Completed Orders: ${context.summary.completedOrders}`,
      `Recorded Completed Revenue: ${aiMoney(context.summary.totalRevenue)}`
    ].join('\n');
  }

  if (
    question.includes('inventory') ||
    question.includes('stock')
  ) {
    if (!context.inventory.length) {
      return 'No inventory records are currently available.';
    }

    return 'Current Inventory:\n' +
      context.inventory.map(item =>
        `• ${item.name}: ${item.quantity} ${item.unit || ''}`
      ).join('\n');
  }

  if (question.includes('order')) {
    return [
      'Order Overview',
      `Total Orders: ${context.summary.totalOrders}`,
      `Pending: ${context.summary.pendingOrders}`,
      `Preparing: ${context.summary.preparingOrders}`,
      `Completed: ${context.summary.completedOrders}`
    ].join('\n');
  }

  if (question.includes('promotion')) {
    if (!context.promotions.length) {
      return 'There are currently no active promotions.';
    }

    return 'Current Active Promotions:\n' +
      context.promotions.map(promo =>
        `• ${promo.name || 'Unnamed Promotion'}`
      ).join('\n');
  }

  if (
    question.includes('menu') ||
    question.includes('food')
  ) {
    if (!context.menu.length) {
      return 'No menu items are currently available.';
    }

    return 'Current Menu:\n' +
      context.menu.map(item =>
        `• ${item.name} (${item.category || 'Uncategorised'}) — ${item.available ? 'Available' : 'Unavailable'}`
      ).join('\n');
  }

  return 'Hello! I am your SmartBite Business Assistant. You can ask me about sales, orders, inventory, menu availability, or promotions.';
}

/* =========================
   Backend API Adapter
========================= */


function formatAssistantReply(content) {
  return String(content ?? '')
    .replace(/^([ \t]*)\*(?!\*)[ \t]+/gm, '$1• ')
    .replace(/\\?\*/g, '');
}

async function askSmartBiteAI(message, role = 'customer') {
  const context = role === 'staff'
    ? getStaffAIContext()
    : getCustomerAIContext();

  if (AI_CONFIG.apiUrl) {
    try {
      const response = await fetch(AI_CONFIG.apiUrl, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify({
          message,
          role: role === 'staff' ? 'owner' : 'customer',
          context
        })
      });

      if (!response.ok) {
        throw new Error(`AI API request failed: ${response.status}`);
      }

      const result = await response.json();

      return result.reply ||
        'Sorry, I could not generate a response.';
    } catch (error) {
      console.error('SmartBite AI API error:', error);

      return 'The AI service is temporarily unavailable. Please try again later.';
    }
  }

  return role === 'staff'
    ? getStaffAIResponse(message)
    : getCustomerAIResponse(message);
}

/* =========================
   Customer Floating Assistant
========================= */

export function mountCustomerAssistant() {
  if (document.getElementById('smartbite-ai-widget')) return;

 if (localStorage.getItem('smartbiteStudentLoggedIn') !== 'true') return;

  const widget = document.createElement('div');
  widget.id = 'smartbite-ai-widget';

  widget.innerHTML = `
    <button
      class="sb-ai-toggle"
      type="button"
      aria-label="Open SmartBite AI Assistant"
      aria-expanded="false"
    >
      ✦
    </button>

    <section class="sb-ai-panel" hidden>
      <header class="sb-ai-header">
        <div>
          <strong>SmartBite Customer Assistant</strong>
          
        </div>
        <button class="sb-ai-close" type="button" aria-label="Close chat">×</button>
      </header>

      <div class="sb-ai-messages" aria-live="polite">
        <div class="sb-ai-message sb-ai-bot">
          Hi! How can I help you today?
        </div>
      </div>

      <form class="sb-ai-form">
        <input
          class="sb-ai-input"
          type="text"
          placeholder="Ask me something..."
          maxlength="500"
          autocomplete="off"
          required
        >
        <button type="submit" aria-label="Send message">➤</button>
      </form>
    </section>
  `;

  document.body.appendChild(widget);

  const toggle = widget.querySelector('.sb-ai-toggle');
  const panel = widget.querySelector('.sb-ai-panel');
  const close = widget.querySelector('.sb-ai-close');
  const form = widget.querySelector('.sb-ai-form');
  const input = widget.querySelector('.sb-ai-input');
  const messages = widget.querySelector('.sb-ai-messages');

  function setOpen(open) {
    panel.hidden = !open;
    toggle.setAttribute('aria-expanded', String(open));

    if (open) input.focus();
  }

  function addMessage(content, type) {
    const message = document.createElement('div');
    message.className = `sb-ai-message sb-ai-${type}`;
    message.textContent = content;
    messages.appendChild(message);
    messages.scrollTop = messages.scrollHeight;
  }

  toggle.addEventListener('click', () => setOpen(panel.hidden));
  close.addEventListener('click', () => setOpen(false));

  
form.addEventListener('submit', async event => {
  event.preventDefault();

  const question = input.value.trim();

  if (!question || form.dataset.busy === 'true') return;

  form.dataset.busy = 'true';

  const sendButton = form.querySelector('button[type="submit"]');

  addMessage(question, 'user');
  input.value = '';

  sendButton.disabled = true;
  input.disabled = true;

  const loadingMessage = document.createElement('div');
  loadingMessage.className = 'sb-ai-message sb-ai-bot';
  loadingMessage.textContent = 'Thinking...';

  messages.appendChild(loadingMessage);
  messages.scrollTop = messages.scrollHeight;

  try {
    const reply = await askSmartBiteAI(question, 'customer');
    loadingMessage.textContent = formatAssistantReply(reply);
  } catch (error) {
    console.error('Customer AI error:', error);
    loadingMessage.textContent =
      'Sorry, something went wrong. Please try again.';
  } finally {
    form.dataset.busy = 'false';
    sendButton.disabled = false;
    input.disabled = false;
    input.focus();
  }
});

}

/* =========================
   Staff AI Insight Chat
========================= */

export function mountStaffAssistant(container) {
  if (!container || container.dataset.aiMounted === 'true') return;

  container.dataset.aiMounted = 'true';

  container.innerHTML = `
    <div class="sb-staff-ai-chat">
      <div class="sb-staff-ai-heading">
        <strong>SmartBite Business Assistant</strong>
       
      </div>

      <div class="sb-staff-ai-messages" aria-live="polite">
        <div class="sb-ai-message sb-ai-bot">
          Hello! Ask me about sales, orders, inventory or promotions.
        </div>
      </div>

      <form class="sb-staff-ai-form">
        <input
          type="text"
          placeholder="Ask about your business..."
          maxlength="500"
          autocomplete="off"
          required
        >
        <button type="submit">Send</button>
      </form>
    </div>
  `;

  const messages = container.querySelector('.sb-staff-ai-messages');
  const form = container.querySelector('.sb-staff-ai-form');
  const input = form.querySelector('input');

  function addMessage(content, type) {
    const message = document.createElement('div');
    message.className = `sb-ai-message sb-ai-${type}`;
    message.textContent = content;
    messages.appendChild(message);
    messages.scrollTop = messages.scrollHeight;
  }

  
form.addEventListener('submit', async event => {
  event.preventDefault();

  const question = input.value.trim();

  if (!question || form.dataset.busy === 'true') return;

  form.dataset.busy = 'true';

  const sendButton = form.querySelector('button[type="submit"]');

  addMessage(question, 'user');
  input.value = '';

  sendButton.disabled = true;
  input.disabled = true;

  const loadingMessage = document.createElement('div');
  loadingMessage.className = 'sb-ai-message sb-ai-bot';
  loadingMessage.textContent = 'Thinking...';

  messages.appendChild(loadingMessage);
  messages.scrollTop = messages.scrollHeight;

  try {
    const reply = await askSmartBiteAI(question, 'staff');
    loadingMessage.textContent = formatAssistantReply(reply);
  } catch (error) {
    console.error('Staff AI error:', error);
    loadingMessage.textContent =
      'Sorry, something went wrong. Please try again.';
  } finally {
    form.dataset.busy = 'false';
    sendButton.disabled = false;
    input.disabled = false;
    input.focus();
  }
});

}
