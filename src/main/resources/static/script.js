const API_URL = '/api/items';

// Which status choices each type can use. Notes have none.
const STATUS_OPTIONS = {
    LEETCODE: ['Solved', 'Revisit'],
    ASSIGNMENT: ['Pending', 'Done'],
    NOTE: []
};

const TYPE_NAMES = {
    LEETCODE: 'LeetCode',
    ASSIGNMENT: 'Assignment',
    NOTE: 'Notes'
};

// Finished items don't count as overdue and don't need a "Mark as done" button.
const FINISHED_STATUSES = ['Solved', 'Done'];

// Page elements we use often
const form = document.getElementById('item-form');
const typeInput = document.getElementById('type');
const statusInput = document.getElementById('status');
const dueDateInput = document.getElementById('due-date');
const titleInput = document.getElementById('title');
const descriptionInput = document.getElementById('description');
const message = document.getElementById('message');
const searchInput = document.getElementById('search');
const itemsBody = document.getElementById('items-body');
const emptyMessage = document.getElementById('empty-message');
const tabs = document.querySelectorAll('.tab');

let currentType = '';       // selected tab ('' means All)
let latestRequest = 0;      // lets us ignore old search results that arrive late

// Helper to retrieve CSRF token
async function getCsrfToken() {
    const match = document.cookie.match(/(?:^|;\s*)XSRF-TOKEN=([^;]+)/);
    if (match) {
        return { headerName: 'X-XSRF-TOKEN', token: decodeURIComponent(match[1]) };
    }
    try {
        const res = await fetch('/api/auth/csrf');
        if (res.ok) {
            return await res.json();
        }
    } catch (e) {
        // ignore
    }
    return null;
}

// Sends a request and returns the JSON reply. Throws an Error if it fails.
async function sendRequest(url, options = {}) {
    options.headers = options.headers || {};
    const method = (options.method || 'GET').toUpperCase();
    if (method !== 'GET' && method !== 'HEAD') {
        const csrf = await getCsrfToken();
        if (csrf) {
            options.headers[csrf.headerName] = csrf.token;
        }
    }

    const response = await fetch(url, options);

    if (response.status === 401 || (response.status === 403 && !options.headers['X-XSRF-TOKEN'])) {
        window.location.href = '/login.html';
        return;
    }

    if (!response.ok) {
        const body = await response.json().catch(() => null);
        throw new Error(body && body.error ? body.error : 'Something went wrong (' + response.status + ')');
    }

    return response.json();
}

function showMessage(text, isError) {
    message.textContent = text;
    message.classList.toggle('error', Boolean(isError));
}

// Today as YYYY-MM-DD in your local time zone.
// (toISOString uses UTC, which can give the wrong day in India.)
function todayString() {
    const now = new Date();
    const month = String(now.getMonth() + 1).padStart(2, '0');
    const day = String(now.getDate()).padStart(2, '0');
    return now.getFullYear() + '-' + month + '-' + day;
}

function isFinished(item) {
    return FINISHED_STATUSES.includes(item.status);
}

function isOverdue(item) {
    // YYYY-MM-DD dates sort correctly when compared as plain text.
    return item.dueDate !== null && item.dueDate < todayString() && !isFinished(item);
}

// Fills the status dropdown with the choices for the selected type.
function updateStatusOptions() {
    const choices = STATUS_OPTIONS[typeInput.value];

    statusInput.innerHTML = '';
    statusInput.add(new Option('None', ''));
    choices.forEach(choice => statusInput.add(new Option(choice, choice)));

    statusInput.disabled = choices.length === 0;
}

// Loads the items for the selected tab and search text.
async function loadItems() {
    const requestNumber = ++latestRequest;

    const params = new URLSearchParams();
    if (currentType) {
        params.set('type', currentType);
    }
    if (searchInput.value.trim()) {
        params.set('search', searchInput.value.trim());
    }

    try {
        const items = await sendRequest(API_URL + '?' + params);

        // If a newer request has started, ignore this older result.
        if (requestNumber === latestRequest && items) {
            renderItems(items);
        }
    } catch (error) {
        showMessage('Could not load items: ' + error.message, true);
    }
}

function renderItems(items) {
    itemsBody.innerHTML = '';
    emptyMessage.hidden = items.length > 0;

    // Newest items first
    items.sort((a, b) => b.id - a.id);
    items.forEach(item => itemsBody.appendChild(createRow(item)));
}

// Adds a table cell. textContent keeps any typed text from being treated as HTML.
function addCell(row, text, className) {
    const cell = document.createElement('td');
    cell.textContent = text;
    if (className) {
        cell.className = className;
    }
    row.appendChild(cell);
    return cell;
}

function createRow(item) {
    const row = document.createElement('tr');

    addCell(row, TYPE_NAMES[item.type], 'nowrap');
    addCell(row, item.title, 'title');
    addCell(row, item.description || '', 'description');
    addCell(row, item.status || '-', 'nowrap');
    const dueCell = addCell(row, item.dueDate || '-', 'nowrap');

    // Red row, plus a word so it doesn't rely on color alone
    if (isOverdue(item)) {
        row.classList.add('overdue');
        const label = document.createElement('span');
        label.className = 'overdue-label';
        label.textContent = 'Overdue';
        dueCell.appendChild(label);
    }

    // Actions column
    const actionCell = addCell(row, '');

    // Mark as done button for unfinished item, a label for finished one and 
    // nothing for notes as there is no status for notes
    // Delete button for every item as student can delete their completed 
    if (item.type === 'NOTE') {
        const deleteButton = document.createElement('button');
        deleteButton.type = 'button';
        deleteButton.className = 'delete';
        deleteButton.textContent = 'Delete';
        deleteButton.addEventListener('click', () => deleteItem(item));
        actionCell.appendChild(deleteButton);
    } else if (isFinished(item)) {
        const label = document.createElement('span');
        label.className = 'completed-label';
        label.textContent = 'Completed';
        actionCell.appendChild(label);

        const deleteButton = document.createElement('button');
        deleteButton.type = 'button';
        deleteButton.className = 'delete';
        deleteButton.textContent = 'Delete';
        deleteButton.addEventListener('click', () => deleteItem(item));
        actionCell.appendChild(deleteButton);
    } else {
        const button = document.createElement('button');
        button.type = 'button';
        button.className = 'done';
        button.textContent = 'Mark as done';
        button.addEventListener('click', () => markAsDone(item));
        actionCell.appendChild(button);

        const deleteButton = document.createElement('button');
        deleteButton.type = 'button';
        deleteButton.className = 'delete';
        deleteButton.textContent = 'Delete';
        deleteButton.addEventListener('click', () => deleteItem(item));
        actionCell.appendChild(deleteButton);
    }

    return row;
}

// Sets the item to its finished status (Solved or Done).
async function markAsDone(item) {
    try {
        const updated = await sendRequest(API_URL + '/' + item.id + '/done', { method: 'PATCH' });
        if (updated) {
            showMessage('"' + item.title + '" marked as ' + updated.status + '.');
            loadItems();
        }
    } catch (error) {
        showMessage(error.message, true);
    }
}

// Deletes a study item
async function deleteItem(item) {
    const confirmed = confirm(
        'Are you sure you want to delete "' + item.title + '"?'
    );
    if (!confirmed) {
        return;
    }
    try {
        const headers = {};
        const csrf = await getCsrfToken();
        if (csrf) {
            headers[csrf.headerName] = csrf.token;
        }

        const response = await fetch(API_URL + '/' + item.id, {
            method: 'DELETE',
            headers: headers
        });

        if (response.status === 401) {
            window.location.href = '/login.html';
            return;
        }

        if (!response.ok) {
            throw new Error('Failed to delete item');
        }

        showMessage('Item deleted successfully.');
        await loadItems();
    } catch (error) {
        showMessage(error.message, true);
    }
}

// Runs when the form is submitted: adds a new item.
form.addEventListener('submit', async event => {
    event.preventDefault(); // stop the browser from reloading the page

    const item = {
        type: typeInput.value,
        title: titleInput.value,
        description: descriptionInput.value || null,
        status: statusInput.value || null,
        dueDate: dueDateInput.value || null
    };

    try {
        await sendRequest(API_URL, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(item)
        });

        form.reset();
        updateStatusOptions();
        showMessage('Item added.');
        loadItems();
    } catch (error) {
        showMessage(error.message, true);
    }
});

// Switching tabs
tabs.forEach(tab => {
    tab.addEventListener('click', () => {
        tabs.forEach(otherTab => otherTab.classList.remove('active'));
        tab.classList.add('active');
        currentType = tab.dataset.type;
        loadItems();
    });
});

// Other form and search events
typeInput.addEventListener('change', updateStatusOptions);
searchInput.addEventListener('input', loadItems);

// Load current user profile for header greeting
async function loadCurrentUser() {
    try {
        const response = await fetch('/api/auth/me');
        if (response.ok) {
            const data = await response.json();
            const greeting = document.getElementById('user-greeting');
            if (greeting && data.name) {
                greeting.textContent = 'Logged in as ' + data.name;
            }
        }
    } catch (e) {
        // ignore
    }
}

// Logout button handling
const logoutBtn = document.getElementById('logout-btn');
if (logoutBtn) {
    logoutBtn.addEventListener('click', async () => {
        const csrf = await getCsrfToken();
        const headers = {};
        if (csrf) {
            headers[csrf.headerName] = csrf.token;
        }
        await fetch('/logout', {
            method: 'POST',
            headers: headers
        });
        window.location.href = '/login.html';
    });
}

// Set up the page when it first opens.
updateStatusOptions();
loadCurrentUser();
loadItems();
