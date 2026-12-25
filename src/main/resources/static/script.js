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
const FINISHED_STATUSES = ['Solved', 'Mastered', 'Done'];

// Page elements we use often
const form = document.getElementById('item-form');
const typeInput = document.getElementById('type');
const statusInput = document.getElementById('status');
const dueDateInput = document.getElementById('due-date');
const titleInput = document.getElementById('title');
const descriptionInput = document.getElementById('description');
const approachInput = document.getElementById('approach');
const mistakeTagInput = document.getElementById('mistake-tag');
const mistakeNoteInput = document.getElementById('mistake-note');
const solveDialog = document.getElementById('solve-dialog');
const solveForm = document.getElementById('solve-form');
const reviewDialog = document.getElementById('review-dialog');
const historyDialog = document.getElementById('history-dialog');
const historyBody = document.getElementById('history-body');
const historyEmpty = document.getElementById('history-empty');
const historyTableWrap = document.getElementById('history-table-wrap');
const historyTitle = document.getElementById('history-title');
let pendingSolveItem = null;
let pendingReviewItem = null;
const message = document.getElementById('message');
const searchInput = document.getElementById('search');
const itemsBody = document.getElementById('items-body');
const emptyMessage = document.getElementById('empty-message');
const tabs = document.querySelectorAll('.tab');
const dueList = document.getElementById('due-items');
const dueEmpty = document.getElementById('due-empty');
const learningText = document.getElementById('learning-text');
const learningMessage = document.getElementById('learning-message');
const learningEntries = document.getElementById('learning-entries');
const learningEmpty = document.getElementById('learning-empty');

let currentType = 'LEETCODE'; // LeetCode is the default tab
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
    const parts = new Intl.DateTimeFormat('en-GB', {
        timeZone: 'Asia/Kolkata', year: 'numeric', month: '2-digit', day: '2-digit'
    }).formatToParts(new Date());
    const values = Object.fromEntries(parts.map(part => [part.type, part.value]));
    return values.year + '-' + values.month + '-' + values.day;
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
    document.getElementById('approach-field').hidden = !(typeInput.value === 'LEETCODE' && statusInput.value === 'Solved');
    document.getElementById('mistake-tag-field').hidden = typeInput.value !== 'LEETCODE';
    document.getElementById('mistake-note-field').hidden = typeInput.value !== 'LEETCODE';
    if (typeInput.value !== 'LEETCODE') {
        mistakeTagInput.value = '';
        mistakeNoteInput.value = '';
    }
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

async function loadDueItems() {
    try {
        const items = await sendRequest(API_URL + '/reviews/due');
        if (!items) return;
        dueList.replaceChildren();
        dueEmpty.hidden = items.length > 0;
        items.forEach(item => {
            const listItem = document.createElement('li');
            const details = document.createElement('details');
            details.open = item.reviewDue;
            const title = document.createElement('summary');
            title.textContent = item.title;
            details.appendChild(title);
            const dueDate = document.createElement('p');
            dueDate.className = 'muted';
            dueDate.textContent = (item.dueDate < todayString() ? 'Overdue since ' : 'Due ') + item.dueDate;
            details.appendChild(dueDate);
            if (item.reviewDue) {
                const reviewButton = document.createElement('button');
                reviewButton.type = 'button';
                reviewButton.className = 'primary';
                reviewButton.textContent = 'Review';
                reviewButton.addEventListener('click', () => openReviewDialog(item));
                details.appendChild(reviewButton);
            } else {
                const doneButton = document.createElement('button');
                doneButton.type = 'button';
                doneButton.className = 'done';
                doneButton.textContent = 'Mark as done';
                doneButton.addEventListener('click', () => markAsDone(item));
                details.appendChild(doneButton);
            }
            listItem.appendChild(details);
            dueList.appendChild(listItem);
        });
    } catch (error) {
        showMessage('Could not load due items: ' + error.message, true);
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
        if (item.type === 'LEETCODE' && ['Solved', 'Mastered'].includes(item.status)) addHistoryButton(actionCell, item);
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

function addReviewPanel(parent, item) {
    const memoryLabel = document.createElement('label');
    memoryLabel.textContent = 'Your approach from memory (one line)';
    const memory = document.createElement('textarea');
    memory.rows = 1;
    memory.maxLength = 2000;
    memoryLabel.appendChild(memory);
    parent.appendChild(memoryLabel);

    const revealButton = document.createElement('button');
    revealButton.type = 'button';
    revealButton.textContent = 'Reveal';
    parent.appendChild(revealButton);

    const comparison = document.createElement('div');
    comparison.className = 'review-comparison';
    comparison.hidden = true;
    parent.appendChild(comparison);
    const columns = document.createElement('div');
    columns.className = 'review-columns';
    comparison.appendChild(columns);
    const memoryTitle = document.createElement('h3');
    memoryTitle.textContent = 'Your recalled approach';
    columns.appendChild(memoryTitle);
    const memoryText = document.createElement('p');
    memoryText.className = 'description';
    columns.appendChild(memoryText);
    const savedTitle = document.createElement('h3');
    savedTitle.textContent = 'Saved approach';
    columns.appendChild(savedTitle);
    const saved = document.createElement('p');
    saved.className = 'description';
    columns.appendChild(saved);
    const descriptionTitle = document.createElement('h3');
    descriptionTitle.textContent = 'Problem description';
    columns.appendChild(descriptionTitle);
    const description = document.createElement('p');
    description.className = 'description';
    columns.appendChild(description);
    const mistakesTitle = document.createElement('h3');
    mistakesTitle.textContent = 'Past mistakes';
    comparison.appendChild(mistakesTitle);
    const mistakes = document.createElement('ul');
    comparison.appendChild(mistakes);

    const mistakeTag = document.createElement('select');
    mistakeTag.setAttribute('aria-label', 'Mistake tag (optional)');
    ['', 'Missed edge case', 'Wrong pattern', 'Time limit', 'Off-by-one', 'Other']
        .forEach(tag => mistakeTag.add(new Option(tag || 'No mistake tag', tag)));
    parent.appendChild(mistakeTag);
    const mistakeNote = document.createElement('input');
    mistakeNote.type = 'text';
    mistakeNote.maxLength = 2000;
    mistakeNote.placeholder = 'Optional mistake note';
    parent.appendChild(mistakeNote);

    const choices = document.createElement('div');
    choices.className = 'review-actions';
    choices.hidden = true;
    ['Easy', 'Hard', 'Forgot'].forEach(choice => {
        const button = document.createElement('button');
        button.type = 'button';
        button.textContent = choice;
        button.addEventListener('click', () => submitReview(item, choice, memory.value, mistakeTag.value, mistakeNote.value));
        choices.appendChild(button);
    });
    parent.appendChild(choices);

    revealButton.addEventListener('click', async () => {
        if (!validApproach(memory.value)) {
            showMessage('Write your approach in one line before revealing.', true);
            memory.focus();
            return;
        }
        try {
            const context = await sendRequest(API_URL + '/' + item.id + '/review-context');
            memoryText.textContent = memory.value;
            saved.textContent = context.approach || 'No saved approach yet. Your recalled approach will be saved as the baseline.';
            description.textContent = context.description || 'No description saved.';
            mistakes.replaceChildren();
            context.mistakes.forEach(entry => {
                const li = document.createElement('li');
                li.textContent = entry.occurredOn + ' — ' + entry.eventType + ': ' + entry.tag + (entry.note ? ' — ' + entry.note : '');
                mistakes.appendChild(li);
            });
            if (!context.mistakes.length) {
                const li = document.createElement('li');
                li.textContent = 'No past mistakes recorded.';
                mistakes.appendChild(li);
            }
            comparison.hidden = false;
            choices.hidden = false;
            revealButton.disabled = true;
            memory.disabled = true;
        } catch (error) {
            showMessage(error.message, true);
        }
    });
}

function openReviewDialog(item) {
    pendingReviewItem = item;
    document.getElementById('review-title').textContent = item.title;
    document.getElementById('review-recall').value = '';
    document.getElementById('review-recall').disabled = false;
    document.getElementById('review-reveal').disabled = false;
    document.getElementById('review-comparison').hidden = true;
    document.getElementById('review-choice-area').hidden = true;
    document.getElementById('review-mistake-tag').value = '';
    document.getElementById('review-mistake-note').value = '';
    reviewDialog.showModal();
    document.getElementById('review-recall').focus();
}

document.getElementById('review-reveal').addEventListener('click', async () => {
    const memory = document.getElementById('review-recall');
    if (!validApproach(memory.value)) {
        showMessage('Write your approach in one line before revealing.', true);
        memory.focus();
        return;
    }
    try {
        const context = await sendRequest(API_URL + '/' + pendingReviewItem.id + '/review-context');
        document.getElementById('review-recalled-text').textContent = memory.value;
        document.getElementById('review-saved-text').textContent = context.approach || 'No saved approach yet. Your recalled approach will be saved as the baseline.';
        document.getElementById('review-description-text').textContent = context.description || 'No description saved.';
        const mistakes = document.getElementById('review-mistakes');
        mistakes.replaceChildren();
        context.mistakes.forEach(entry => {
            const li = document.createElement('li');
            li.textContent = entry.occurredOn + ' — ' + entry.eventType + ': ' + entry.tag + (entry.note ? ' — ' + entry.note : '');
            mistakes.appendChild(li);
        });
        if (!context.mistakes.length) {
            const li = document.createElement('li');
            li.textContent = 'No past mistakes recorded.';
            mistakes.appendChild(li);
        }
        document.getElementById('review-comparison').hidden = false;
        document.getElementById('review-choice-area').hidden = false;
        const buttons = document.getElementById('review-choice-buttons');
        buttons.replaceChildren();
        ['Easy', 'Hard', 'Forgot'].forEach(choice => {
            const button = document.createElement('button');
            button.type = 'button';
            button.textContent = choice;
            button.addEventListener('click', () => submitReview(pendingReviewItem, choice, memory.value,
                document.getElementById('review-mistake-tag').value,
                document.getElementById('review-mistake-note').value));
            buttons.appendChild(button);
        });
        document.getElementById('review-reveal').disabled = true;
        memory.disabled = true;
    } catch (error) {
        showMessage(error.message, true);
    }
});

document.getElementById('close-review').addEventListener('click', () => reviewDialog.close());

function validApproach(text) {
    return text.trim().length > 0 && !/[\r\n]/.test(text.trim());
}

function addHistoryButton(actionCell, item) {
    const button = document.createElement('button');
    button.type = 'button';
    button.textContent = 'Review history';
    button.addEventListener('click', async () => {
        try {
            const history = await sendRequest(API_URL + '/' + item.id + '/reviews');
            renderReviewHistory(item, history || []);
        } catch (error) {
            showMessage(error.message, true);
        }
    });
    actionCell.appendChild(button);
}

function renderReviewHistory(item, history) {
    historyTitle.textContent = 'Review history — ' + item.title;
    historyBody.replaceChildren();
    historyEmpty.hidden = history.length > 0;
    historyTableWrap.hidden = history.length === 0;

    const newestFirst = [...history].sort((a, b) =>
        b.reviewedOn.localeCompare(a.reviewedOn) || (b.id || 0) - (a.id || 0));
    newestFirst.forEach(entry => {
        const row = document.createElement('tr');
        addHistoryCell(row, formatHistoryDate(entry.reviewedOn), 'Reviewed on');
        const choiceCell = addHistoryCell(row, '', 'Choice');
        const choice = document.createElement('span');
        choice.className = 'review-choice ' + String(entry.choice).toLowerCase();
        choice.textContent = entry.choice;
        choiceCell.appendChild(choice);
        addHistoryCell(row, entry.intervalDays + (entry.intervalDays === 1 ? ' day' : ' days'), 'Gap before');
        addHistoryCell(row, entry.nextReviewDate ? formatHistoryDate(entry.nextReviewDate) : 'Mastered', 'Next review');
        historyBody.appendChild(row);
    });
    historyDialog.showModal();
    document.getElementById('close-history').focus();
}

function addHistoryCell(row, text, label) {
    const cell = document.createElement('td');
    cell.dataset.label = label;
    cell.textContent = text;
    row.appendChild(cell);
    return cell;
}

function formatHistoryDate(value) {
    const [year, month, day] = value.split('-').map(Number);
    const date = new Date(Date.UTC(year, month - 1, day));
    return new Intl.DateTimeFormat('en-GB', {
        day: '2-digit', month: 'short', year: 'numeric', timeZone: 'UTC'
    }).format(date);
}

document.getElementById('close-history').addEventListener('click', () => historyDialog.close());

async function submitReview(item, choice, recalledApproach, mistakeTag, mistakeNote) {
    if (!validApproach(recalledApproach)) {
        showMessage('Write your approach in one line.', true);
        return;
    }
    try {
        await sendRequest(API_URL + '/' + item.id + '/reviews', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ choice, recalledApproach, mistakeTag: mistakeTag || null, mistakeNote: mistakeNote || null })
        });
        showMessage('Review saved: ' + choice + '.');
        reviewDialog.close();
        pendingReviewItem = null;
        await loadItems();
        await loadDueItems();
        await loadDashboard();
    } catch (error) {
        showMessage(error.message, true);
    }
}

// LeetCode solves use one form so the approach and optional mistake are submitted together.
async function markAsDone(item) {
    if (item.type === 'LEETCODE') {
        pendingSolveItem = item;
        solveForm.reset();
        solveDialog.showModal();
        document.getElementById('solve-approach').focus();
        return;
    }
    await saveMarkAsDone(item, null, null, null);
}

async function saveMarkAsDone(item, approach, mistakeTag, mistakeNote) {
    try {
        const updated = await sendRequest(API_URL + '/' + item.id + '/done', {
            method: 'PATCH', headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ approach, mistakeTag: mistakeTag || null, mistakeNote: mistakeNote || null })
        });
        if (updated) {
            showMessage('"' + item.title + '" marked as ' + updated.status + '.');
            loadItems();
            loadDueItems();
            loadDashboard();
            return true;
        }
    } catch (error) {
        showMessage(error.message, true);
    }
    return false;
}

solveForm.addEventListener('submit', async event => {
    event.preventDefault();
    const approach = document.getElementById('solve-approach').value;
    if (!validApproach(approach)) {
        showMessage('Approach must contain one non-empty line.', true);
        return;
    }
    const saved = await saveMarkAsDone(pendingSolveItem, approach,
        document.getElementById('solve-mistake-tag').value || null,
        document.getElementById('solve-mistake-note').value || null);
    if (saved) {
        solveDialog.close();
        pendingSolveItem = null;
    }
});

document.getElementById('cancel-solve').addEventListener('click', () => {
    solveDialog.close();
    pendingSolveItem = null;
});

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
        await loadDueItems();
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
        approach: approachInput.value || null,
        mistakeTag: typeInput.value === 'LEETCODE' ? (mistakeTagInput.value || null) : null,
        mistakeNote: typeInput.value === 'LEETCODE' ? (mistakeNoteInput.value || null) : null,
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
        approachInput.value = '';
        mistakeTagInput.value = '';
        mistakeNoteInput.value = '';
        showMessage('Item added.');
        loadItems();
        loadDueItems();
        loadDashboard();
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
statusInput.addEventListener('change', updateStatusOptions);
searchInput.addEventListener('input', loadItems);

async function loadDashboard() {
    try {
        const data = await sendRequest('/api/items/dashboard');
        document.getElementById('daily-goal').value = data.dailyGoal;
        document.getElementById('dashboard-summary').textContent =
            'Today: ' + data.solvesToday + ' solves + ' + data.reviewsToday + ' reviews = ' + data.progressToday +
            ' / ' + data.dailyGoal + '. Current streak: ' + data.currentStreak + ' days. Longest: ' + data.longestStreak + ' days.';
        const counts = document.getElementById('mistake-counts');
        counts.replaceChildren();
        Object.entries(data.mistakeCounts).forEach(([tag, count]) => {
            const chip = document.createElement('span');
            chip.className = 'mistake-count';
            chip.textContent = tag + ': ' + count;
            counts.appendChild(chip);
        });
        const heatmap = document.getElementById('activity-heatmap');
        const monthLabels = document.getElementById('heatmap-months');
        heatmap.replaceChildren();
        monthLabels.replaceChildren();
        monthLabels.style.gridTemplateColumns = 'repeat(53, minmax(0, 1fr))';
        data.activity.forEach((day, index) => {
            const date = new Date(day.date + 'T00:00:00');
            if (date.getDate() === 1 || index === 0) {
                const label = document.createElement('span');
                label.textContent = new Intl.DateTimeFormat('en', { month: 'short', timeZone: 'UTC' }).format(date);
                label.style.gridColumnStart = String(Math.floor(index / 7) + 1);
                label.style.gridRow = '1';
                monthLabels.appendChild(label);
            }
            const cell = document.createElement('span');
            const amount = day.completions;
            cell.className = 'heat-cell ' + (amount === 0 ? 'level-0' : amount === 1 ? 'level-1' : amount < 4 ? 'level-2' : 'level-3');
            cell.title = day.date + ': ' + day.solves + ' solves, ' + day.reviews + ' reviews, ' + day.completions + ' completed items; goal ' + day.goal + (day.goalMet ? ' met' : '');
            cell.setAttribute('aria-label', cell.title);
            heatmap.appendChild(cell);
        });
    } catch (error) {
        showMessage('Could not load dashboard: ' + error.message, true);
    }
}

async function loadTodayLearning() {
    try {
        const data = await sendRequest('/api/learning');
        document.getElementById('learning-date').textContent = formatHistoryDate(data.today);
        learningText.value = data.todayEntry ? data.todayEntry.text : '';
        learningEntries.replaceChildren();
        learningEmpty.hidden = data.entries.length > 0;
        data.entries.forEach(entry => {
            const article = document.createElement('article');
            article.className = 'learning-entry';
            const date = document.createElement('time');
            date.dateTime = entry.date;
            date.textContent = formatHistoryDate(entry.date);
            const text = document.createElement('p');
            text.textContent = entry.text;
            article.appendChild(date);
            article.appendChild(text);
            learningEntries.appendChild(article);
        });
    } catch (error) {
        learningMessage.textContent = 'Could not load entries: ' + error.message;
        learningMessage.classList.add('error');
    }
}

document.getElementById('save-learning').addEventListener('click', async () => {
    const text = learningText.value;
    if (!text.trim()) {
        learningMessage.textContent = 'Write something you learned before saving.';
        learningMessage.classList.add('error');
        return;
    }
    if (text.length > 1000) {
        learningMessage.textContent = 'Entries can be up to 1000 characters.';
        learningMessage.classList.add('error');
        return;
    }
    try {
        await sendRequest('/api/learning/today', {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ text })
        });
        learningMessage.textContent = 'Today’s learning saved.';
        learningMessage.classList.remove('error');
        await loadTodayLearning();
    } catch (error) {
        learningMessage.textContent = error.message;
        learningMessage.classList.add('error');
    }
});

document.getElementById('save-goal').addEventListener('click', async () => {
    const dailyGoal = Number(document.getElementById('daily-goal').value);
    try {
        await sendRequest('/api/items/dashboard/goal', {
            method: 'PUT', headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ dailyGoal })
        });
        showMessage('Daily goal saved.');
        await loadDashboard();
    } catch (error) {
        showMessage(error.message, true);
    }
});

// Load current user profile for header greeting
async function loadCurrentUser() {
    try {
        const response = await fetch('/api/auth/me');
        if (response.ok) {
            const data = await response.json();
            const greeting = document.getElementById('user-greeting');
            if (greeting && data.name) {
                greeting.textContent = 'Welcome, ' + data.name + '!';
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
loadDueItems();
loadDashboard();
loadTodayLearning();
