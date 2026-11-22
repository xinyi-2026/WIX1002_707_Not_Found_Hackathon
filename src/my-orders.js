
const orders = [
  {
    id: 'SB1024',
    date: 'Today · 12:30 PM',
    status: 'Preparing',
    type: 'current',
    items: [
      {
        name: 'Nasi Lemak',
        quantity: 1,
        price: 8.50,
        image: 'https://images.unsplash.com/photo-1603133872878-684f208fb84b?w=600'
      }
    ],
    total: 8.50
  },
  {
    id: 'SB1023',
    date: 'Today · 11:15 AM',
    status: 'Ready for Pickup',
    type: 'current',
    items: [
      {
        name: 'Chicken Rice',
        quantity: 1,
        price: 9.00,
        image: 'https://images.unsplash.com/photo-1512058564366-18510be2db19?w=600'
      }
    ],
    total: 9.00
  },
  {
    id: 'SB1020',
    date: 'Yesterday · 1:20 PM',
    status: 'Completed',
    type: 'history',
    items: [
      {
        name: 'Mee Goreng',
        quantity: 1,
        price: 7.50,
        image: 'https://images.unsplash.com/photo-1555126634-323283e090fa?w=600'
      }
    ],
    total: 7.50
  }
]

const ordersList = document.querySelector('#orders-list')
const tabs = document.querySelectorAll('.order-tab')

let currentTab = 'current'

// Display order list
function renderOrders() {
  const filteredOrders = orders.filter(order => order.type === currentTab)

  if (filteredOrders.length === 0) {
    ordersList.innerHTML = '<p>No orders found.</p>'
    return
  }

  ordersList.innerHTML = filteredOrders.map(order => `
    <article class="order-card">
      <div class="order-card-top">
        <div>
          <h3>Order #${order.id}</h3>
          <p>${order.date}</p>
        </div>
        <span class="order-status">${order.status}</span>
      </div>

      <div class="order-card-items">
        ${order.items.map(item => `
          <div class="order-item">
            <img src="${item.image}" alt="${item.name}">
            <div>
              <h4>${item.name}</h4>
              <p>Quantity: ${item.quantity}</p>
            </div>
          </div>
        `).join('')}
      </div>

      <div class="order-card-bottom">
        <strong>Total: RM ${order.total.toFixed(2)}</strong>
        <button class="view-details" data-id="${order.id}">
          View Details →
        </button>
      </div>
    </article>
  `).join('')

  document.querySelectorAll('.view-details').forEach(button => {
    button.addEventListener('click', () => {
      showOrderDetails(button.dataset.id)
    })
  })
}

// Display individual order details
function showOrderDetails(orderId) {
  const order = orders.find(item => item.id === orderId)

  if (!order) return

  const progressSteps = [
    'Order Placed',
    'Order Confirmed',
    'Preparing',
    'Ready for Pickup',
    'Completed'
  ]

  const currentStep = progressSteps.indexOf(order.status)

  ordersList.innerHTML = `
    <button class="back-button" id="back-button">
      ← Back to My Orders
    </button>

    <div class="order-detail-card">
      <h2>Order #${order.id}</h2>
      <p>${order.date}</p>
      <span class="order-status">${order.status}</span>

      <h3>Order Items</h3>

      ${order.items.map(item => `
        <div class="detail-item">
          <img src="${item.image}" alt="${item.name}">
          <div>
            <h4>${item.name}</h4>
            <p>Quantity: ${item.quantity}</p>
            <p>RM ${item.price.toFixed(2)}</p>
          </div>
        </div>
      `).join('')}

      <h3>Total: RM ${order.total.toFixed(2)}</h3>

      <h3>Order Progress</h3>

      <div class="order-progress">
        ${progressSteps.map((step, index) => `
          <div class="progress-step ${index <= currentStep ? 'completed' : ''}">
            <span class="progress-dot"></span>
            <span>${step}</span>
          </div>
        `).join('')}
      </div>
    </div>
  `

  document.querySelector('#back-button').addEventListener('click', () => {
  renderOrders()
})
}

// Switch between Current Orders and Order History
tabs.forEach(tab => {
  tab.addEventListener('click', () => {
    currentTab = tab.dataset.tab

    tabs.forEach(item => item.classList.remove('active'))
    tab.classList.add('active')

    renderOrders()
  })
})

// Initial display
renderOrders()
