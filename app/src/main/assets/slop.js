(() => {
  'use strict';

  const STORAGE_KEY = 'neva.slop.entries.v2';
  const SETTINGS_KEY = 'neva.slop.settings.v1';

  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => Array.from(root.querySelectorAll(selector));

  const escapeHtml = (value) => String(value)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');

  const bridge = () => window.SlopNative;

  const nativeCall = (name, ...args) => {
    try {
      const api = bridge();
      if (api && typeof api[name] === 'function') {
        return api[name](...args);
      }
    } catch (error) {
      console.warn('[SlopNative]', error);
    }
    return undefined;
  };

  const CONFETTI = ['✨', '🚀', '🎉', '💜', '🌈', '⭐', '🔥', '🧠', '🎊', '💫'];
  const QUOTES = [
    'Pro Tip: Notes are 100% more effective when you write them down. ✨',
    'Did you know? The average human forgets 4,000 things per day. Neva AI remembers 0 of them. 🤖',
    'Success is just a bunch of small notes with really good gradients. 🌈',
    'Your productivity would be even higher if you stopped reading this quote. 😅',
    'AI is transforming everything, including this sentence. 🚀',
    'Fun fact: 87% of statistics in apps are made up. This one too. 📊',
    'In a world full of tabs, be a note. 💜',
    'Neva AI: because thinking is hard and gradients are easy. 🧠',
    'You miss 100% of the notes you don\'t take. And 100% of the ones you do, apparently. 📝',
  ];

  const SETTINGS_DEFS = [
    { key: 'aiMagic', icon: '✨', title: 'AI Magic Mode', sub: 'Adds 100% more AI to everything. Does nothing.', def: true },
    { key: 'gradients', icon: '🌈', title: 'Maximum Gradients', sub: 'The gradients stay either way. But nice try!', def: true },
    { key: 'emojis', icon: '🤖', title: 'Emojis Everywhere', sub: 'Yes. Everywhere. There is no off switch for the emojis.', def: true },
    { key: 'useless', icon: '📣', title: 'Useless Marketing Text', sub: 'We paid an AI to write this. It shows.', def: true },
    { key: 'turbo', icon: '🚀', title: 'Turbo Productivity', sub: 'Makes notes load before you tap them. (Not really.)', def: true },
    { key: 'cloud', icon: '💾', title: 'Cloud AI Sync', sub: 'Your notes stay local. The cloud is just for vibes.', def: false },
    { key: 'haptics', icon: '📳', title: 'Haptic Slop', sub: 'Nice little buzzes when you tap things. Very tactile.', def: true },
  ];

  let entries = loadEntries();
  let filter = 'all';
  let currentView = 'home';
  let editingId = null;
  let draftType = 'task';
  let reminderOn = false;
  let editorOpen = false;
  let confirmOpen = false;
  let confirmCallback = null;
  let settings = loadSettings();
  let quoteIndex = 0;

  function uid() {
    if (window.crypto && typeof window.crypto.randomUUID === 'function') {
      return window.crypto.randomUUID();
    }
    return `slop-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;
  }

  function loadEntries() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      const parsed = raw ? JSON.parse(raw) : [];
      if (!Array.isArray(parsed)) return [];
      return parsed
        .filter((entry) => entry && typeof entry.id === 'string' && typeof entry.title === 'string')
        .map((entry) => ({
          id: entry.id,
          title: entry.title,
          isTask: entry.isTask !== false,
          isCompleted: !!entry.isCompleted,
          createdAt: Number(entry.createdAt) || Date.now(),
          updatedAt: Number(entry.updatedAt) || Date.now(),
          completedAt: entry.completedAt ? Number(entry.completedAt) : null,
          notifyAt: entry.notifyAt ? Number(entry.notifyAt) : null,
        }));
    } catch (error) {
      console.warn('[Neva] Failed to load entries', error);
      return [];
    }
  }

  function saveEntries() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(entries));
    } catch (error) {
      console.warn('[Neva] Failed to save entries', error);
    }
  }

  function loadSettings() {
    const defaults = {};
    SETTINGS_DEFS.forEach((def) => { defaults[def.key] = def.def; });

    try {
      const raw = localStorage.getItem(SETTINGS_KEY);
      if (!raw) return defaults;
      return Object.assign(defaults, JSON.parse(raw));
    } catch (error) {
      return defaults;
    }
  }

  function saveSettings() {
    try {
      localStorage.setItem(SETTINGS_KEY, JSON.stringify(settings));
    } catch (error) {
      console.warn('[Neva] Failed to save settings', error);
    }
  }

  function toast(message, duration = 2600) {
    const container = $('#toasts');
    if (!container) return;

    while (container.children.length >= 3) {
      container.firstElementChild.remove();
    }

    const node = document.createElement('div');
    node.className = 'toast';
    node.textContent = message;
    container.appendChild(node);

    window.setTimeout(() => {
      node.classList.add('out');
      window.setTimeout(() => node.remove(), 260);
    }, duration);
  }

  function confettiBurst(count = 16) {
    const layer = $('#confetti');
    if (!layer) return;

    for (let index = 0; index < count; index += 1) {
      const bit = document.createElement('span');
      bit.className = 'confetti-bit';
      bit.textContent = CONFETTI[Math.floor(Math.random() * CONFETTI.length)];
      bit.style.left = `${Math.random() * 100}%`;
      bit.style.animationDelay = `${Math.random() * 0.35}s`;
      bit.style.fontSize = `${16 + Math.random() * 18}px`;
      layer.appendChild(bit);
      window.setTimeout(() => bit.remove(), 2300);
    }
  }

  function timeAgo(timestamp) {
    const seconds = Math.max(1, Math.floor((Date.now() - timestamp) / 1000));
    if (seconds < 60) return 'just now';
    const minutes = Math.floor(seconds / 60);
    if (minutes < 60) return `${minutes}m ago`;
    const hours = Math.floor(minutes / 60);
    if (hours < 24) return `${hours}h ago`;
    const days = Math.floor(hours / 24);
    return `${days}d ago`;
  }

  function formatReminder(timestamp) {
    const diff = timestamp - Date.now();
    if (diff <= 0) return '⏰ overdue';
    const minutes = Math.round(diff / 60000);
    if (minutes < 60) return `⏰ in ${Math.max(1, minutes)}m`;
    const hours = Math.round(minutes / 60);
    if (hours < 24) return `⏰ in ${hours}h`;
    const days = Math.round(hours / 24);
    return `⏰ in ${days}d`;
  }

  function toDatetimeLocal(timestamp) {
    const date = new Date(timestamp);
    const pad = (value) => String(value).padStart(2, '0');
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
  }

  function fromDatetimeLocal(value) {
    if (!value) return NaN;
    return new Date(value).getTime();
  }

  function vibeScore() {
    const done = entries.filter((entry) => entry.isTask && entry.isCompleted).length;
    return Math.min(99, 42 + done * 11 + entries.length * 3);
  }

  function sortedEntries() {
    const sorted = [...entries].sort((a, b) => {
      if (a.isCompleted !== b.isCompleted) return a.isCompleted ? 1 : -1;
      const aTime = a.isCompleted ? (a.completedAt || a.createdAt) : a.createdAt;
      const bTime = b.isCompleted ? (b.completedAt || b.createdAt) : b.createdAt;
      return (bTime - aTime) || a.id.localeCompare(b.id);
    });

    if (filter === 'tasks') return sorted.filter((entry) => entry.isTask);
    if (filter === 'notes') return sorted.filter((entry) => !entry.isTask);
    return sorted;
  }

  function entryMarkup(entry) {
    const isTask = entry.isTask;
    const done = isTask && entry.isCompleted;
    const checkEmoji = isTask ? (done ? '✅' : '🔲') : '📝';
    const checkClass = isTask ? (done ? 'done' : '') : 'note';
    const checkAction = isTask ? 'complete' : 'edit';
    const createdLabel = done && entry.completedAt
      ? `✅ done ${timeAgo(entry.completedAt)}`
      : `🕒 ${timeAgo(entry.createdAt)}`;
    const reminderChip = entry.notifyAt && !done
      ? `<span class="reminder">${formatReminder(entry.notifyAt)}</span>`
      : '';

    return `
      <article class="entry${done ? ' done' : ''}" data-id="${escapeHtml(entry.id)}">
        <button class="entry-check ${checkClass}" data-entry-action="${checkAction}" aria-label="${isTask ? (done ? 'Mark as not done' : 'Mark as done') : 'Edit note'}">${checkEmoji}</button>
        <div class="entry-body" data-entry-action="edit">
          <div class="entry-title">${escapeHtml(entry.title)}</div>
          <div class="entry-meta">
            <span>✨ AI-enhanced</span>
            <span>•</span>
            <span>${createdLabel}</span>
            ${reminderChip}
          </div>
        </div>
        <div class="entry-actions">
          <button class="icon-btn" data-entry-action="share" aria-label="Share">📤</button>
          <button class="icon-btn" data-entry-action="edit" aria-label="Edit">✏️</button>
          <button class="icon-btn" data-entry-action="delete" aria-label="Delete">🗑️</button>
        </div>
      </article>
    `;
  }

  function emptyMarkup() {
    const variants = {
      all: {
        emoji: '🎉',
        title: 'No notes yet! ✨',
        copy: 'Your AI-powered journey of extreme productivity begins with a single tap. Let\'s make it ✨magical✨!',
      },
      tasks: {
        emoji: '✅',
        title: 'No tasks yet! 🚀',
        copy: 'Your todo list is beautifully empty. AI says that\'s either amazing or suspicious. 🤖',
      },
      notes: {
        emoji: '📝',
        title: 'No notes yet! 💡',
        copy: 'Ideas come and go. Mostly go. Capture one before it escapes! ✨',
      },
    };

    const variant = variants[filter] || variants.all;

    return `
      <div class="empty">
        <span class="empty-emoji">${variant.emoji}</span>
        <h3>${variant.title}</h3>
        <p>${variant.copy}</p>
        <button class="btn btn-primary" data-action="new-entry">✨ Create Your First Masterpiece 🚀</button>
      </div>
    `;
  }

  function renderList() {
    const list = $('#entryList');
    const countPill = $('#countPill');
    if (!list) return;

    const visible = sortedEntries();

    if (countPill) {
      const done = entries.filter((entry) => entry.isTask && entry.isCompleted).length;
      countPill.textContent = `${entries.length} item${entries.length === 1 ? '' : 's'} • ${done} done ✨`;
    }

    list.innerHTML = visible.length === 0
      ? emptyMarkup()
      : visible.map(entryMarkup).join('');
  }

  function updateAiBubble() {
    const bubble = $('#aiBubble');
    if (!bubble) return;

    const total = entries.length;
    const tasks = entries.filter((entry) => entry.isTask).length;
    const notes = total - tasks;
    const done = entries.filter((entry) => entry.isTask && entry.isCompleted).length;

    if (total === 0) {
      bubble.innerHTML = '💡 I analyzed all <b>0</b> of your notes and generated <b>0</b> insights. You\'re doing amazing! Keep up the ✨magic✨!';
      return;
    }

    bubble.innerHTML = `💡 I analyzed your <b>${total}</b> item${total === 1 ? '' : 's'} (${notes} note${notes === 1 ? '' : 's'}, ${tasks} task${tasks === 1 ? '' : 's'}) and found <b>${Math.max(1, done + 1)}</b> breakthrough insights! You\'ve completed <b>${done}</b> of them. Vibe score: <b>${vibeScore()}%</b> 🚀`;
  }

  function updateInsights() {
    const total = entries.length;
    const tasks = entries.filter((entry) => entry.isTask);
    const done = tasks.filter((entry) => entry.isCompleted).length;
    const rate = tasks.length > 0 ? Math.round((done / tasks.length) * 100) : 0;

    const statTotal = $('#statTotal');
    const statDone = $('#statDone');
    const statRate = $('#statRate');
    const metricProductivity = $('#metricProductivity');
    const insightSummary = $('#insightSummary');
    const metricVibes = $('#metricVibes');

    if (statTotal) statTotal.textContent = String(total);
    if (statDone) statDone.textContent = String(done);
    if (statRate) statRate.textContent = `${rate}%`;
    if (metricProductivity) metricProductivity.textContent = `${vibeScore()}%`;
    if (metricVibes) metricVibes.textContent = rate > 69 ? 'Immaculate ✨' : 'Ascending 🚀';
    if (insightSummary) {
      insightSummary.textContent = total === 0
        ? 'You have 0 notes. Your productivity is technically infinite. 🚀'
        : `You have ${total} item${total === 1 ? '' : 's'} and ${done} completion${done === 1 ? '' : 's'}. AI has determined your productivity is ${vibeScore()}% of its theoretical maximum. Incredible stuff. 🤖`;
    }
  }

  function renderAll() {
    renderList();
    updateAiBubble();
    updateInsights();
  }

  /* ---------- Editor ---------- */

  function setReminderOn(value) {
    reminderOn = value;
    const toggle = $('#reminderSwitch');
    const picker = $('#reminderPicker');
    const error = $('#reminderError');
    if (toggle) toggle.setAttribute('aria-checked', String(value));
    if (picker) picker.hidden = !value;
    if (error) error.hidden = true;

    if (value) {
      const input = $('#reminderAt');
      if (input) {
        const current = fromDatetimeLocal(input.value);
        if (!current || Number.isNaN(current) || current <= Date.now()) {
          input.value = toDatetimeLocal(Date.now() + 5 * 60 * 1000);
        }
      }
    }
  }

  function setEditorType(type) {
    draftType = type;
    const noteButton = $('#typeNote');
    const taskButton = $('#typeTask');
    const reminderBox = $('#reminderBox');

    if (noteButton) noteButton.classList.toggle('is-active', type === 'note');
    if (taskButton) taskButton.classList.toggle('is-active', type === 'task');
    if (reminderBox) reminderBox.style.display = type === 'task' ? '' : 'none';
    if (type === 'note') setReminderOn(false);
  }

  function clearEditorErrors() {
    const editorError = $('#editorError');
    const reminderError = $('#reminderError');
    if (editorError) editorError.hidden = true;
    if (reminderError) reminderError.hidden = true;
  }

  function openEditor(entry, prefillText = '') {
    editingId = entry ? entry.id : null;

    const title = $('#entryTitle');
    const badge = $('#editorBadge');
    const heading = $('#editorTitle');
    const saveButton = $('#saveEntryBtn');
    const deleteButton = $('#deleteEntryBtn');

    if (title) {
      title.value = entry ? entry.title : prefillText;
    }

    if (entry) {
      if (badge) badge.textContent = '✏️ EDIT MODE';
      if (heading) heading.textContent = 'Edit Your Masterpiece 🎨';
      if (saveButton) saveButton.textContent = '✨ Save with AI Magic 🚀';
      if (deleteButton) deleteButton.hidden = false;
      setEditorType(entry.isTask ? 'task' : 'note');
      setReminderOn(!!entry.notifyAt && entry.notifyAt > Date.now());
      const reminderInput = $('#reminderAt');
      if (reminderInput) {
        reminderInput.value = toDatetimeLocal(entry.notifyAt && entry.notifyAt > Date.now()
          ? entry.notifyAt
          : Date.now() + 5 * 60 * 1000);
      }
    } else {
      if (badge) badge.textContent = '✨ NEW MASTERPIECE';
      if (heading) heading.textContent = 'Create Something Amazing 🚀';
      if (saveButton) saveButton.textContent = '✨ Save with AI Magic 🚀';
      if (deleteButton) deleteButton.hidden = true;
      setEditorType('task');
      setReminderOn(false);
      const reminderInput = $('#reminderAt');
      if (reminderInput) {
        reminderInput.value = toDatetimeLocal(Date.now() + 5 * 60 * 1000);
      }
    }

    clearEditorErrors();

    const overlay = $('#editorOverlay');
    if (overlay) overlay.hidden = false;
    editorOpen = true;

    const sheet = overlay ? overlay.querySelector('.sheet') : null;
    if (sheet) sheet.scrollTop = 0;

    if (!entry && title) {
      window.setTimeout(() => title.focus(), 120);
    }
  }

  function closeEditor() {
    const overlay = $('#editorOverlay');
    if (overlay) overlay.hidden = true;
    editorOpen = false;
    editingId = null;
  }

  function saveEditor() {
    const titleInput = $('#entryTitle');
    const title = titleInput ? titleInput.value.trim() : '';
    const editorError = $('#editorError');
    const reminderError = $('#reminderError');

    if (editorError) editorError.hidden = true;
    if (reminderError) reminderError.hidden = true;

    if (!title) {
      if (editorError) editorError.hidden = false;
      toast('🤖 Even AI needs a title! Type literally anything ✨');
      return;
    }

    let notifyAt = null;

    if (draftType === 'task' && reminderOn) {
      const reminderInput = $('#reminderAt');
      const timestamp = fromDatetimeLocal(reminderInput ? reminderInput.value : '');

      if (!timestamp || Number.isNaN(timestamp)) {
        if (reminderError) {
          reminderError.textContent = '⏰ Pick a time first! Time is a social construct, but still.';
          reminderError.hidden = false;
        }
        return;
      }

      if (timestamp <= Date.now()) {
        if (reminderError) {
          reminderError.textContent = '⏰ Pick a future time, time traveler!';
          reminderError.hidden = false;
        }
        return;
      }

      notifyAt = timestamp;
    }

    const now = Date.now();

    if (editingId) {
      const entry = entries.find((item) => item.id === editingId);
      if (!entry) {
        closeEditor();
        return;
      }

      entry.title = title;
      entry.isTask = draftType === 'task';
      entry.updatedAt = now;
      entry.notifyAt = entry.isTask ? notifyAt : null;

      if (!entry.isTask) {
        entry.isCompleted = false;
        entry.completedAt = null;
      }

      if (entry.notifyAt) {
        nativeCall('scheduleReminder', entry.id, entry.title, entry.notifyAt);
      } else {
        nativeCall('cancelReminder', entry.id);
      }

      toast('✨ Saved with AI Magic! Your note is now 100% more magical. 🚀');
    } else {
      const entry = {
        id: uid(),
        title,
        isTask: draftType === 'task',
        isCompleted: false,
        createdAt: now,
        updatedAt: now,
        completedAt: null,
        notifyAt: draftType === 'task' ? notifyAt : null,
      };

      entries.push(entry);

      if (entry.notifyAt) {
        nativeCall('scheduleReminder', entry.id, entry.title, entry.notifyAt);
      }

      confettiBurst(14);
      toast('🎉 Masterpiece created! AI is extremely proud of you. 🤖💜');
    }

    saveEntries();
    closeEditor();
    renderAll();
  }

  /* ---------- Entry actions ---------- */

  function toggleComplete(entry) {
    const now = Date.now();
    entry.isCompleted = !entry.isCompleted;
    entry.completedAt = entry.isCompleted ? now : null;
    entry.updatedAt = now;

    if (entry.isCompleted) {
      nativeCall('cancelReminder', entry.id);
      confettiBurst(18);
      toast('🎉 Task completed! Your productivity just went up by 1000%. 🚀');
    } else {
      if (entry.notifyAt && entry.notifyAt > now) {
        nativeCall('scheduleReminder', entry.id, entry.title, entry.notifyAt);
      }
      toast('🔄 Task un-completed! That\'s growth mindset, baby. 🌱');
    }

    saveEntries();
    renderAll();
  }

  function shareEntry(entry) {
    const message = `✨📝 ${entry.title} 📝✨\n\n— Shared from Neva AI, the world's most AI-powered note-taking experience 🚀🤖`;

    if (bridge() && typeof bridge().shareText === 'function') {
      nativeCall('shareText', message);
      return;
    }

    if (navigator.clipboard && navigator.clipboard.writeText) {
      navigator.clipboard.writeText(message)
        .then(() => toast('📋 Copied to clipboard! Share it with the world! 🌍'))
        .catch(() => toast('📤 Sharing is not available in this demo, but the vibes are! ✨'));
      return;
    }

    toast('📤 Sharing is not available in this demo, but the vibes are! ✨');
  }

  function openConfirm(title, message, onYes) {
    const overlay = $('#confirmOverlay');
    const titleNode = $('#confirmTitle');
    const messageNode = $('#confirmMessage');

    if (titleNode) titleNode.textContent = title;
    if (messageNode) messageNode.textContent = message;
    if (overlay) overlay.hidden = false;

    confirmOpen = true;
    confirmCallback = onYes;
  }

  function closeConfirm() {
    const overlay = $('#confirmOverlay');
    if (overlay) overlay.hidden = true;
    confirmOpen = false;
    confirmCallback = null;
  }

  function askDelete(entry) {
    openConfirm(
      'Delete this masterpiece? 🗑️',
      `"${entry.title.slice(0, 80)}" will be gone forever. AI will remember it fondly. 🤖💔`,
      () => {
        entries = entries.filter((item) => item.id !== entry.id);
        nativeCall('cancelReminder', entry.id);
        saveEntries();
        closeEditor();
        renderAll();
        toast('🗑️ Deleted! AI has already moved on. 🤖');
      },
    );
  }

  /* ---------- Views ---------- */

  function switchView(view) {
    currentView = view;

    $$('.view').forEach((section) => {
      section.classList.toggle('view-active', section.id === `view-${view}`);
    });

    $$('.nav-btn').forEach((button) => {
      button.classList.toggle('is-active', button.dataset.view === view);
    });

    if (view === 'insights') updateInsights();
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  /* ---------- Settings ---------- */

  function renderSettings() {
    const container = $('#settingsList');
    if (!container) return;

    container.innerHTML = SETTINGS_DEFS.map((def) => `
      <div class="setting-row">
        <span class="setting-icon">${def.icon}</span>
        <div class="setting-text">
          <div class="setting-title">${def.title}</div>
          <div class="setting-sub">${def.sub}</div>
        </div>
        <button class="switch" data-setting="${def.key}" role="switch" aria-checked="${settings[def.key] ? 'true' : 'false'}" aria-label="${def.title}"><span></span></button>
      </div>
    `).join('');
  }

  function toggleSetting(key) {
    settings[key] = !settings[key];
    saveSettings();

    const button = document.querySelector(`[data-setting="${key}"]`);
    if (button) button.setAttribute('aria-checked', String(settings[key]));

    if (settings.haptics) nativeCall('hapticFeedback');

    if (key === 'gradients' && !settings.gradients) {
      toast('🌈 Gradients disabled?! Just kidding. The gradients are forever. 💜');
      return;
    }
    if (key === 'emojis' && !settings.emojis) {
      toast('😅 The emojis cannot be stopped. They are self-sustaining now. 🤖✨');
      return;
    }
    if (key === 'cloud' && settings.cloud) {
      toast('☁️ Cloud AI Sync enabled! (It\'s local. There is no cloud. But it sounds impressive!)');
      return;
    }

    const def = SETTINGS_DEFS.find((item) => item.key === key);
    toast(`✅ ${def ? def.title : 'Setting'} updated! AI has been notified. 🤖`);
  }

  /* ---------- Magic lab ---------- */

  function appendMagic(text, who = 'bot') {
    const log = $('#magicLog');
    if (!log) return;

    const node = document.createElement('div');
    node.className = `chat-msg ${who}`;
    node.innerHTML = text;
    log.appendChild(node);
    log.scrollTop = log.scrollHeight;
  }

  function magicInsight() {
    const total = entries.length;
    const tasks = entries.filter((entry) => entry.isTask);
    const done = tasks.filter((entry) => entry.isCompleted).length;
    const notes = total - tasks.length;
    const smile = total === 0 ? 'a mysterious void of pure potential' : `${total} whole item${total === 1 ? '' : 's'}`;
    const rate = tasks.length > 0 ? Math.round((done / tasks.length) * 100) : 0;

    const insights = [
      `🧠 I analyzed your ${smile} and determined you are <b>${vibeScore()}%</b> more productive than yesterday. I have no idea what yesterday was. 📈`,
      `✨ Insight: You have ${notes} note${notes === 1 ? '' : 's'} and ${tasks.length} task${tasks.length === 1 ? '' : 's'}. If you multiply that by AI, you get <b>${total * 10 + 7}</b>. Trust me, I'm an AI. 🤖`,
      `🚀 Breakthrough! Your completion rate is <b>${rate}%</b>. Statistically, that's somewhere between 0% and 100%. Incredible stuff. 🎯`,
      `💡 AI says: the best way to be productive is to write everything down. It also says the best way to write everything down is Neva AI. Convenient! 😉`,
      `🌈 Gradient analysis complete: your notes are <b>${vibeScore()}%</b> vibier than the average person's. Also I made that up. 💜`,
      `🧪 Deep neural insight: you have <b>${total}</b> item${total === 1 ? '' : 's'}. That's a lot if you think about it. Or very few. It's a number. ✨`,
    ];

    const pick = insights[Math.floor(Math.random() * insights.length)];

    appendMagic('✨ Generate AI Insight 🚀', 'user');
    window.setTimeout(() => appendMagic(pick, 'bot'), 500);
  }

  /* ---------- Event wiring ---------- */

  document.addEventListener('click', (event) => {
    const button = event.target.closest('button');
    if (button && settings.haptics) {
      nativeCall('hapticFeedback');
    }

    const actionTarget = event.target.closest('[data-action]');
    if (actionTarget) {
      const action = actionTarget.dataset.action;

      switch (action) {
        case 'new-entry':
          openEditor(null);
          return;
        case 'close-editor':
          closeEditor();
          return;
        case 'save-entry':
          saveEditor();
          return;
        case 'delete-editing': {
          const entry = entries.find((item) => item.id === editingId);
          if (entry) askDelete(entry);
          return;
        }
        case 'scroll-ai': {
          const panel = $('#ai-panel');
          if (panel) panel.scrollIntoView({ behavior: 'smooth', block: 'center' });
          return;
        }
        case 'upgrade':
          confettiBurst(10);
          toast('💳 Payment declined by your future self. But thanks for the vibes! ✨');
          return;
        case 'confirm-no':
          closeConfirm();
          return;
        case 'confirm-yes': {
          const callback = confirmCallback;
          closeConfirm();
          if (callback) callback();
          return;
        }
        case 'magic-insight':
          magicInsight();
          return;
        case 'magic-organize':
          appendMagic('🤖 Auto-Organize Everything', 'user');
          window.setTimeout(() => appendMagic('✅ Done! I reorganized everything by "vibes" and changed absolutely nothing. You\'re welcome! ✨', 'bot'), 500);
          return;
        case 'magic-clean':
          appendMagic('🧹 AI Cleanup (Vibes Only)', 'user');
          window.setTimeout(() => appendMagic('🧽 AI cleanup complete! I couldn\'t find any clutter, so I sprayed some lavender mist instead. 🌿✨', 'bot'), 500);
          return;
        default:
          break;
      }
    }

    const aiChip = event.target.closest('[data-ai]');
    if (aiChip) {
      const feature = aiChip.dataset.ai;
      toast(`🤖 "${feature}" is thinking… ⚠️ Error: this feature does nothing! Enjoy the gradient. 🌈`);
      return;
    }

    const filterButton = event.target.closest('[data-filter]');
    if (filterButton) {
      filter = filterButton.dataset.filter;
      $$('.filter').forEach((button) => {
        button.classList.toggle('is-active', button.dataset.filter === filter);
      });
      renderList();
      return;
    }

    const navButton = event.target.closest('[data-view]');
    if (navButton) {
      switchView(navButton.dataset.view);
      return;
    }

    const settingButton = event.target.closest('[data-setting]');
    if (settingButton) {
      toggleSetting(settingButton.dataset.setting);
      return;
    }

    const typeButton = event.target.closest('[data-type]');
    if (typeButton) {
      setEditorType(typeButton.dataset.type);
      return;
    }

    if (event.target.closest('#reminderSwitch')) {
      setReminderOn(!reminderOn);
      return;
    }

    const entryAction = event.target.closest('[data-entry-action]');
    if (entryAction) {
      const card = entryAction.closest('.entry');
      const entry = card ? entries.find((item) => item.id === card.dataset.id) : null;
      if (!entry) return;

      const action = entryAction.dataset.entryAction;
      if (action === 'complete') toggleComplete(entry);
      else if (action === 'edit') openEditor(entry);
      else if (action === 'delete') askDelete(entry);
      else if (action === 'share') shareEntry(entry);
      return;
    }

    if (event.target.id === 'editorOverlay') {
      closeEditor();
      return;
    }

    if (event.target.id === 'confirmOverlay') {
      closeConfirm();
    }
  });

  const titleInput = $('#entryTitle');
  if (titleInput) {
    titleInput.addEventListener('input', () => {
      const error = $('#editorError');
      if (error) error.hidden = true;
    });
  }

  const reminderInput = $('#reminderAt');
  if (reminderInput) {
    reminderInput.addEventListener('change', () => {
      const error = $('#reminderError');
      if (error) error.hidden = true;
    });
  }

  /* ---------- Native bridge hooks ---------- */

  window.slopNativeIntent = (payload) => {
    if (!payload) return;

    if (payload.share) {
      openEditor(null, String(payload.share));
      toast('📥 Shared text imported! AI cleaned it up for you. (It didn\'t.) ✨');
    }

    if (payload.entryId) {
      const entry = entries.find((item) => item.id === payload.entryId);
      if (entry) {
        openEditor(entry);
      } else {
        toast('🤖 AI searched everywhere but couldn\'t find that note. It may have ascended. ✨');
      }
    }
  };

  window.slopBack = () => {
    if (confirmOpen) {
      closeConfirm();
      return true;
    }
    if (editorOpen) {
      closeEditor();
      return true;
    }
    if (currentView !== 'home') {
      switchView('home');
      return true;
    }
    return false;
  };

  /* ---------- Ambient slop ---------- */

  function rotateQuote() {
    const quote = $('#quoteText');
    if (!quote) return;
    quoteIndex = (quoteIndex + 1) % QUOTES.length;
    quote.textContent = QUOTES[quoteIndex];
  }

  function init() {
    renderSettings();
    renderAll();

    window.setInterval(rotateQuote, 5500);
    window.setInterval(() => {
      if (document.hidden) return;
      const bubble = $('#aiBubble');
      if (!bubble) return;
      updateAiBubble();
    }, 30000);
  }

  init();
})();
