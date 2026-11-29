

/* =========================
   SmartBite Dynamic Pickup Time
========================= */

const CAPACITY_KEY = 'smartbitePickupCapacity';
const API_BASE_URL = 'http://localhost:8080/api';
const ORDER_KEY = 'smartbiteOrderDraft';

const isLoggedIn =
  localStorage.getItem('smartbiteStudentLoggedIn') === 'true';

function readJSON(key, fallback) {
  try {
    return JSON.parse(localStorage.getItem(key)) ?? fallback;
  } catch (error) {
    console.error(`Unable to read ${key}:`, error);
    return fallback;
  }
}

const orderDraft = readJSON(ORDER_KEY, null);

if (!isLoggedIn || !orderDraft?.items?.length) {
  alert('Please log in and complete checkout first.');

  window.location.replace(
    !isLoggedIn ? 'index.html' : 'cart.html'
  );
} else {
  initializePickupPage();
}

function initializePickupPage() {

  const OPEN_TIME = 9 * 60;
  const CLOSE_TIME = 17 * 60;
  const SLOT_DURATION = 15;
  const PREPARATION_MINUTES = 15;
  const MAX_VISIBLE_SLOTS = 6;
  let visibleSlotCount = MAX_VISIBLE_SLOTS;

const showMoreButton = document.getElementById('show-more-slots');
  const DEFAULT_CAPACITY = 10;

  const dateInput = document.getElementById('pickup-date');
  const slotsContainer = document.getElementById('pickup-slots');
  const selectedTime = document.getElementById('selected-pickup-time');
  const selectedDateText = document.getElementById('selected-pickup-date');
  const confirmButton = document.getElementById('confirm-pickup-button');
  const statusMessage = document.getElementById('pickup-status-message');

  let selectedWindow = null;
  let selectedDate = getTodayDate();
  let backendPickupSlots = [];

  const alreadyConfirmed = orderDraft.pickupConfirmed === true;

  if (alreadyConfirmed && orderDraft.pickup) {
    selectedDate = orderDraft.pickup.date;
    selectedWindow = orderDraft.pickup.window;
  }

  // Local date
  function getTodayDate() {
    const now = new Date();

    const year = now.getFullYear();
    const month = String(now.getMonth() + 1).padStart(2, '0');
    const day = String(now.getDate()).padStart(2, '0');

    return `${year}-${month}-${day}`;
  }

  function formatDate(dateString) {
    return new Date(`${dateString}T00:00:00`).toLocaleDateString(
      'en-MY',
      {
        weekday: 'long',
        day: 'numeric',
        month: 'long',
        year: 'numeric'
      }
    );
  }

  async function loadBackendPickupSlots() {
  try {
    const response = await fetch(`${API_BASE_URL}/pickup-slots`);

    if (!response.ok) {
      throw new Error('Unable to load pickup slots.');
    }

    const slots = await response.json();

    const today = getTodayDate();

    backendPickupSlots = slots.filter(slot =>
      slot.date >= today
    );

    if (!alreadyConfirmed) {
      const now = new Date();

      const earliestAllowedStart =
        now.getHours() * 60 +
        now.getMinutes() +
        PREPARATION_MINUTES;

      const hasEligibleSlots = backendPickupSlots.some(slot => {
        if (slot.date !== selectedDate) {
          return false;
        }

        if (slot.date !== today) {
          return true;
        }

        const startTime = slot.time.split('-')[0];
        const [hours, minutes] = startTime.split(':').map(Number);

        return hours * 60 + minutes >= earliestAllowedStart;
      });

      if (!hasEligibleSlots) {
        const nextDate = [...new Set(
          backendPickupSlots
            .filter(slot => slot.date > today)
            .map(slot => slot.date)
        )].sort()[0];

        if (nextDate) {
          selectedDate = nextDate;
          dateInput.value = nextDate;
        }
      }
    }

    renderPickupSlots();

  } catch (error) {
    console.error('Error loading pickup slots:', error);

    statusMessage.textContent =
      'Unable to load pickup availability. Please try again.';
  }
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

  function escapeHTML(value) {
    return String(value ?? '').replace(/[&<>"']/g, (character) => ({
      '&': '&amp;',
      '<': '&lt;',
      '>': '&gt;',
      '"': '&quot;',
      "'": '&#39;'
    })[character]);
  }

  // Load date-based capacity data
  function loadCapacityData() {
    let saved = null;

    try {
      saved = JSON.parse(
        localStorage.getItem(CAPACITY_KEY) || 'null'
      );
    } catch (error) {
      console.error('Unable to load pickup capacity:', error);
    }

    // Migrate previous array-based data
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
        CAPACITY_KEY,
        JSON.stringify(migrated)
      );

      return migrated;
    }

    return saved && typeof saved === 'object' ? saved : {};
  }

  function getSlotCapacity(date, windowLabel) {
    const data = loadCapacityData();
    const savedSlot = data[date]?.[windowLabel] || {};

    return {
      maxOrders:
        Number.isInteger(savedSlot.maxOrders) &&
        savedSlot.maxOrders > 0
          ? savedSlot.maxOrders
          : DEFAULT_CAPACITY,

      bookedOrders:
        Number.isInteger(savedSlot.bookedOrders) &&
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

  // Generate the upcoming pickup windows
  function generateUpcomingSlots() {
  const now = new Date();

  const earliestAllowedStart =
    now.getHours() * 60 +
    now.getMinutes() +
    PREPARATION_MINUTES;

  return backendPickupSlots
    .filter(slot => {
      if (slot.date !== selectedDate) {
        return false;
      }

      // Future dates can show all available slots.
      if (slot.date !== getTodayDate()) {
        return true;
      }

      // Today's slots must allow 15 minutes of preparation.
      const startTime = slot.time.split('-')[0];
      const [hours, minutes] = startTime.split(':').map(Number);

      const slotStartMinutes = hours * 60 + minutes;

      return slotStartMinutes >= earliestAllowedStart;
    })
    .sort((a, b) =>
      a.date.localeCompare(b.date) ||
      a.time.localeCompare(b.time)
    )
    .map(slot => ({
      slotId: slot.slotId,
      window: slot.time,
      maxOrders: slot.capacity,
      bookedOrders: slot.bookedOrders,
      remaining: slot.availableCapacity
    }));
}

  function updateSelectionDisplay() {
    selectedTime.textContent =
      selectedWindow || 'No pickup time selected';

    selectedDateText.textContent = selectedWindow
      ? formatDate(selectedDate)
      : 'Please select an available pickup window.';

    confirmButton.disabled =
      !selectedWindow || alreadyConfirmed;
  }

  // Render the next six pickup windows
  function renderPickupSlots() {
    const slots = generateUpcomingSlots();

    if (slots.length === 0) {
      showMoreButton.hidden = true;
      slotsContainer.innerHTML = `
        <p class="no-pickup-slots">
          No pickup windows are available for this date.
          Please choose another date.
        </p>
      `;

      selectedWindow = null;
      updateSelectionDisplay();
      return;
    }

    const selectedSlot = slots.find(
      (slot) => slot.window === selectedWindow
    );

    if (
      selectedSlot &&
      selectedSlot.remaining === 0 &&
      !alreadyConfirmed
    ) {
      selectedWindow = null;
    }

    showMoreButton.hidden = slots.length <= visibleSlotCount;

    slotsContainer.innerHTML = slots.slice(0, visibleSlotCount).map((slot) => {

      const status = getStatus(
        slot.maxOrders,
        slot.bookedOrders
      );

      const isSelected = selectedWindow === slot.window;
      const isFull = slot.remaining === 0;

      return `
        <button
          type="button"
          class="pickup-slot-card
            ${isFull ? 'is-full' : ''}
            ${isSelected ? 'is-selected' : ''}"
          data-pickup-window="${escapeHTML(slot.window)}"
          aria-pressed="${isSelected}"
          ${isFull || alreadyConfirmed ? 'disabled' : ''}
        >
          <span class="pickup-slot-time">
            ${escapeHTML(slot.window)}
          </span>

          <div class="pickup-slot-footer">

            <span class="pickup-slot-remaining">
              ${slot.remaining} slots left
            </span>

            <span class="pickup-slot-status ${status.className}">
              ${status.label}
            </span>

          </div>
        </button>
      `;
    }).join('');

    updateSelectionDisplay();
  }
  showMoreButton.addEventListener('click', () => {
  visibleSlotCount += MAX_VISIBLE_SLOTS;
  renderPickupSlots();
});
  // Initialize date picker
  dateInput.min = getTodayDate();
  dateInput.value = selectedDate;
  dateInput.disabled = alreadyConfirmed;

  if (alreadyConfirmed) {
    statusMessage.textContent =
      'Your pickup time has already been reserved.';
  }

  // Select a pickup window
  slotsContainer.addEventListener('click', (event) => {
    const button = event.target.closest('[data-pickup-window]');

    if (!button || button.disabled || alreadyConfirmed) return;

    selectedWindow = button.dataset.pickupWindow;

    statusMessage.textContent = '';

    renderPickupSlots();
  });

  // Select another pickup date
  dateInput.addEventListener('change', () => {
    if (!dateInput.value) return;

    selectedDate = dateInput.value;
    selectedWindow = null;

    statusMessage.textContent = '';
    visibleSlotCount = MAX_VISIBLE_SLOTS;
    renderPickupSlots();
  });

  // Sync with Staff capacity changes in other tabs
  window.addEventListener('storage', (event) => {
    if (event.key !== CAPACITY_KEY) return;

    selectedWindow = null;
    statusMessage.textContent =
      'Pickup availability has been updated. Please select again.';

    renderPickupSlots();
  });

    
// Confirm pickup time
    confirmButton.addEventListener('click', async () => {

      if (!selectedWindow || alreadyConfirmed) return;

      // Find the selected slot from backend data
      const selectedSlot = backendPickupSlots.find(slot =>
        slot.date === selectedDate &&
        slot.time === selectedWindow
      );

      if (!selectedSlot) {
        alert('Pickup slot not found. Please select another slot.');
        return;
      }

      confirmButton.disabled = true;
      statusMessage.textContent = 'Reserving your pickup time...';

      try {
        const response = await fetch(
          `${API_BASE_URL}/pickup-reservations`,
          {
            method: 'POST',
            headers: {
              'Content-Type': 'application/json'
            },
            body: JSON.stringify({
              slotId: selectedSlot.slotId
            })
          }
        );

        const result = await response.json();

        if (!response.ok) {
          throw new Error(result.error || 'Unable to reserve pickup slot.');
        }

        // Save the confirmed pickup information
        orderDraft.pickup = {
          date: selectedSlot.date,
          window: selectedSlot.time,
          slotId: selectedSlot.slotId
        };

        orderDraft.pickupConfirmed = true;

        localStorage.setItem(
          ORDER_KEY,
          JSON.stringify(orderDraft)
        );

        // Continue to order confirmation
        window.location.href = 'order-confirmation.html';

      } catch (error) {
        console.error('Pickup reservation failed:', error);

        statusMessage.textContent = error.message;
        alert(error.message);

        confirmButton.disabled = false;
      }
    });
    
  loadBackendPickupSlots();
}
