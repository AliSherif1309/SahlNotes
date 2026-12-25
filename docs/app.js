import { initializeApp } from 'https://www.gstatic.com/firebasejs/11.6.1/firebase-app.js';
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signInWithRedirect,
  getRedirectResult,
  signOut as fbSignOut,
  onAuthStateChanged,
} from 'https://www.gstatic.com/firebasejs/11.6.1/firebase-auth.js';
import {
  initializeFirestore,
  getFirestore,
  persistentLocalCache,
  persistentMultipleTabManager,
  collection,
  doc,
  setDoc,
  onSnapshot,
} from 'https://www.gstatic.com/firebasejs/11.6.1/firebase-firestore.js';

// ============================================================================
// Firebase Configuration (Shared with Android SahlNotes)
// ============================================================================

const firebaseConfig = {
  apiKey: "AIzaSyDo454puoDQT7kGCBwN95T2g1mcpQ186sY",
  authDomain: "sahlnotes.firebaseapp.com",
  projectId: "sahlnotes",
  storageBucket: "sahlnotes.firebasestorage.app",
  messagingSenderId: "633869090861",
  appId: "1:633869090861:web:ae8bbb240762b74b4ef8a4"
};

const firebaseApp = initializeApp(firebaseConfig);
const auth = getAuth(firebaseApp);

let firestoreDb;
try {
  firestoreDb = initializeFirestore(firebaseApp, {
    localCache: persistentLocalCache({
      tabManager: persistentMultipleTabManager(),
    }),
  });
} catch {
  try {
    firestoreDb = initializeFirestore(firebaseApp, {
      localCache: persistentLocalCache(),
    });
  } catch {
    firestoreDb = getFirestore(firebaseApp);
  }
}

const googleProvider = new GoogleAuthProvider();
googleProvider.setCustomParameters({ prompt: 'select_account' });

const REDIRECT_FALLBACK_CODES = new Set([
  'auth/popup-blocked',
  'auth/operation-not-supported-in-this-environment',
  'auth/cancelled-popup-request',
]);
const REDIRECT_FLAG = 'sahlnotes_auth_redirect';

// ============================================================================
// Constants, Colors & Bilingual Dictionary (EN / AR)
// ============================================================================

const NOTE_COLORS = [
  { key: 'default', swatch: '#164236', en: 'Emerald', ar: 'زمردي' },
  { key: 'gold', swatch: '#7B6A2E', en: 'Warm Gold', ar: 'ذهبي دافئ' },
  { key: 'maroon', swatch: '#8A384A', en: 'Qatar Maroon', ar: 'عنابي قطري' },
  { key: 'navy', swatch: '#2E618F', en: 'Night Navy', ar: 'كحلي ليلي' },
  { key: 'olive', swatch: '#477850', en: 'Olive', ar: 'زيتوني' },
  { key: 'plum', swatch: '#674C8C', en: 'Smoky Plum', ar: 'برقوقي داكن' },
];

const LOCAL_STORAGE_KEY = 'sahlnotes_local_cache_v1';
const PREFS_STORAGE_KEY = 'sahlnotes_prefs_v1';
const TRASH_RETENTION_MS = 30 * 24 * 60 * 60 * 1000;

const STRINGS = {
  en: {
    appName: 'SahlNotes',
    offlineBadge: 'Offline-first · Real-time sync · Zero ads',
    signInSubtitle: 'Sign in with Google to sync notes, checklists, labels, and reminders in real time with SahlNotes Android.',
    signInGoogle: 'Continue with Google',
    continueOffline: 'Use offline locally without signing in',
    switchLang: 'العربية',
    navNotes: 'Notes',
    navPinned: 'Pinned',
    navLabels: 'Labels',
    navArchive: 'Archive',
    navTrash: 'Trash',
    editLabels: 'Manage',
    manageLabelsTitle: 'Manage Labels',
    installApp: 'Install App',
    syncSyncing: 'Syncing…',
    syncSynced: 'Synced',
    syncOffline: 'Offline',
    syncLocal: 'Local only',
    syncError: 'Sync error',
    searchPlaceholder: 'Search notes, checklists, labels…',
    gridLabel: 'Masonry',
    listLabel: 'List',
    alertsOff: 'Alerts',
    alertsOn: 'Alerts On',
    alertsBlocked: 'Blocked',
    emptyTrash: 'Empty Trash',
    tabNote: 'Note',
    tabChecklist: 'Checklist',
    qcTitlePlaceholder: 'Title (optional)…',
    qcBodyPlaceholder: 'Take a quick note… (Ctrl+Enter to save)',
    qcItemPlaceholder: 'Add checklist item and press Enter…',
    addItem: 'Add',
    noLabel: 'No label',
    clear: 'Clear',
    saveSticky: '+ Save Note',
    trashNotice: 'Notes in Trash are automatically purged after 30 days.',
    sectionPinned: 'Pinned',
    sectionOthers: 'Others',
    untitled: 'Untitled note',
    emptyNotesTitle: 'No notes yet',
    emptyNotesHint: 'Use the sticky quick-capture bar above to save a note in 1 second.',
    emptyPinnedTitle: 'No pinned notes',
    emptyPinnedHint: 'Pin important notes to keep them at the top.',
    emptyArchiveTitle: 'Archive is empty',
    emptyArchiveHint: 'Archived notes stay safely tucked away here.',
    emptyTrashTitle: 'Trash is empty',
    emptyTrashHint: 'Deleted notes stay here for 30 days before permanent removal.',
    emptySearchTitle: 'No matching notes',
    emptySearchHint: 'Try a different word or clear your search.',
    stickyFocusBadge: 'Sticky Focus',
    reminderLabel: 'Reminder',
    repeatNone: 'One-time',
    repeatDaily: 'Daily',
    repeatWeekly: 'Weekly',
    repeatMonthly: 'Monthly',
    removeReminder: 'Remove',
    createLabel: 'Create',
    copy: 'Copy',
    archive: 'Archive',
    unarchive: 'Unarchive',
    delete: 'Trash',
    restore: 'Restore',
    deleteForever: 'Delete Forever',
    convertToChecklist: 'To checklist',
    convertToText: 'To text',
    completedCount: (n) => `Completed (${n})`,
    moreCompleted: (n) => `+${n} completed`,
    savedToast: 'Note saved',
    copiedToast: 'Copied to clipboard',
    archivedToast: 'Moved to Archive',
    unarchivedToast: 'Moved back to Notes',
    trashedToast: 'Moved to Trash',
    restoredToast: 'Note restored',
    deletedForeverToast: 'Deleted permanently',
    trashEmptiedToast: 'Trash emptied',
    alertsEnabledToast: 'Desktop reminder notifications enabled',
    alertsBlockedToast: 'Notifications are blocked by your browser',
    offlineUserTitle: 'Local Offline Mode',
    offlineUserSub: 'Tap icon to sign in with Google',
    signOutTitle: 'Sign out',
    signInTitle: 'Sign in with Google',
    notesCountSub: (n) => `${n} note${n === 1 ? '' : 's'}`,
    confirmEmptyTrash: 'Permanently delete all notes in Trash?',
    confirmDeleteForever: 'Permanently delete this note? This cannot be undone.',
    confirmDeleteLabel: 'Delete this label from all notes?',
    noLabelsYet: 'No labels yet',
    popoutTitle: 'Pop out sticky window',
    editedPrefix: 'Edited',
    filterAll: 'All',
    filterPinned: 'Pinned',
    filterChecklists: 'Checklists',
    filterReminders: 'Reminders',
    filterLocked: 'Locked',
    uncheckAll: 'Uncheck all',
    markdownPreview: 'Markdown preview',
    markdownEdit: 'Edit text',
    lockedPreview: 'Locked note · Tap to open',
    confirmOpenLocked: 'This note is locked on Android. Reveal it in this browser session?',
    wikiNotFound: 'No note with that title found',
  },
  ar: {
    appName: 'سهل للملاحظات',
    offlineBadge: 'بلا إنترنت · مزامنة فورية · بدون إعلانات',
    signInSubtitle: 'سجّل الدخول بحساب Google لمزامنة ملاحظاتك وقوائمك وتصنيفاتك وتذكيراتك فورياً مع سهل للملاحظات على أندرويد.',
    signInGoogle: 'المتابعة بحساب Google',
    continueOffline: 'الاستخدام محلياً بلا تسجيل دخول',
    switchLang: 'English',
    navNotes: 'الملاحظات',
    navPinned: 'المثبّتة',
    navLabels: 'التصنيفات',
    navArchive: 'الأرشيف',
    navTrash: 'سلة المهملات',
    editLabels: 'إدارة',
    manageLabelsTitle: 'إدارة التصنيفات',
    installApp: 'تثبيت التطبيق',
    syncSyncing: 'جاري المزامنة…',
    syncSynced: 'تمت المزامنة',
    syncOffline: 'غير متصل',
    syncLocal: 'محلي فقط',
    syncError: 'خطأ بالمزامنة',
    searchPlaceholder: 'ابحث في الملاحظات والقوائم والتصنيفات…',
    gridLabel: 'شبكة',
    listLabel: 'قائمة',
    alertsOff: 'التنبيهات',
    alertsOn: 'التنبيهات مفعّلة',
    alertsBlocked: 'محظورة',
    emptyTrash: 'إفراغ السلة',
    tabNote: 'ملاحظة',
    tabChecklist: 'قائمة مهام',
    qcTitlePlaceholder: 'العنوان (اختياري)…',
    qcBodyPlaceholder: 'اكتب ملاحظة سريعة… (Ctrl+Enter للحفظ)',
    qcItemPlaceholder: 'أضف عنصراً واضغط Enter…',
    addItem: 'إضافة',
    noLabel: 'بدون تصنيف',
    clear: 'مسح',
    saveSticky: '+ حفظ الملاحظة',
    trashNotice: 'تُحذف الملاحظات في سلة المهملات نهائياً تلقائياً بعد ٣٠ يوماً.',
    sectionPinned: 'مثبّتة',
    sectionOthers: 'أخرى',
    untitled: 'ملاحظة بدون عنوان',
    emptyNotesTitle: 'لا توجد ملاحظات بعد',
    emptyNotesHint: 'استخدم شريط الإضافة السريعة بالأعلى لحفظ ملاحظتك في ثانية واحدة.',
    emptyPinnedTitle: 'لا توجد ملاحظات مثبّتة',
    emptyPinnedHint: 'ثبّت الملاحظات المهمة لتبقى دائماً في الأعلى.',
    emptyArchiveTitle: 'الأرشيف فارغ',
    emptyArchiveHint: 'تُحفظ الملاحظات المؤرشفة هنا بعيداً عن القائمة الرئيسية.',
    emptyTrashTitle: 'سلة المهملات فارغة',
    emptyTrashHint: 'تبقى الملاحظات المحذوفة هنا ٣٠ يوماً قبل الحذف النهائي.',
    emptySearchTitle: 'لا توجد نتائج مطابقة',
    emptySearchHint: 'جرّب كلمة أخرى أو امسح البحث.',
    stickyFocusBadge: 'ملاحظة لاصقة',
    reminderLabel: 'التذكير',
    repeatNone: 'مرة واحدة',
    repeatDaily: 'يومياً',
    repeatWeekly: 'أسبوعياً',
    repeatMonthly: 'شهرياً',
    removeReminder: 'إزالة',
    createLabel: 'إنشاء',
    copy: 'نسخ',
    archive: 'أرشفة',
    unarchive: 'إلغاء الأرشفة',
    delete: 'سلة المهملات',
    restore: 'استعادة',
    deleteForever: 'حذف نهائي',
    convertToChecklist: 'إلى قائمة',
    convertToText: 'إلى نص',
    completedCount: (n) => `المكتملة (${n})`,
    moreCompleted: (n) => `+${n} مكتملة`,
    savedToast: 'تم حفظ الملاحظة',
    copiedToast: 'تم النسخ إلى الحافظة',
    archivedToast: 'تمت الأرشفة',
    unarchivedToast: 'أُعيدت إلى الملاحظات',
    trashedToast: 'نُقلت إلى سلة المهملات',
    restoredToast: 'تمت الاستعادة',
    deletedForeverToast: 'تم الحذف نهائياً',
    trashEmptiedToast: 'تم إفراغ السلة',
    alertsEnabledToast: 'تم تفعيل تنبيهات التذكير على سطح المكتب',
    alertsBlockedToast: 'الإشعارات محظورة في إعدادات المتصفح',
    offlineUserTitle: 'الوضع المحلي',
    offlineUserSub: 'اضغط الأيقونة لتسجيل الدخول بحساب Google',
    signOutTitle: 'تسجيل الخروج',
    signInTitle: 'تسجيل الدخول بحساب Google',
    notesCountSub: (n) => `${n} ملاحظة`,
    confirmEmptyTrash: 'هل تريد حذف جميع الملاحظات في سلة المهملات نهائياً؟',
    confirmDeleteForever: 'حذف هذه الملاحظة نهائياً؟ لا يمكن التراجع عن ذلك.',
    confirmDeleteLabel: 'حذف هذا التصنيف من جميع الملاحظات؟',
    noLabelsYet: 'لا توجد تصنيفات بعد',
    popoutTitle: 'فتح في نافذة لاصقة عائمة',
    editedPrefix: 'آخر تعديل',
    filterAll: 'الكل',
    filterPinned: 'المثبّتة',
    filterChecklists: 'القوائم',
    filterReminders: 'التذكيرات',
    filterLocked: 'المقفلة',
    uncheckAll: 'إلغاء تحديد الكل',
    markdownPreview: 'معاينة Markdown',
    markdownEdit: 'تحرير النص',
    lockedPreview: 'ملاحظة مقفلة · اضغط للفتح',
    confirmOpenLocked: 'هذه الملاحظة مقفلة على أندرويد. هل تريد عرضها في هذه الجلسة؟',
    wikiNotFound: 'لم يُعثر على ملاحظة بهذا العنوان',
  },
};

// ============================================================================
// Arabic Search Normalization (1:1 parity with Android ArabicSearchNormalizer)
// ============================================================================

function normalizeArabicSearch(input) {
  if (!input) return '';
  let out = '';
  let lastSpace = true;
  for (const ch of String(input)) {
    const code = ch.charCodeAt(0);
    // Strip tashkeel / harakat / tatweel
    if (
      code === 0x0640 ||
      (code >= 0x064b && code <= 0x065f) ||
      code === 0x0670 ||
      (code >= 0x06d6 && code <= 0x06ed)
    ) {
      continue;
    }
    let mapped = ch;
    if (ch === '\u0623' || ch === '\u0625' || ch === '\u0622' || ch === '\u0671') mapped = '\u0627';
    else if (ch === '\u0629') mapped = '\u0647';
    else if (ch === '\u0649') mapped = '\u064A';
    else if (code >= 0x0660 && code <= 0x0669) mapped = String.fromCharCode(48 + (code - 0x0660));
    else if (code >= 0x06f0 && code <= 0x06f9) mapped = String.fromCharCode(48 + (code - 0x06f0));

    if (/\s/.test(mapped)) {
      if (!lastSpace) {
        out += ' ';
        lastSpace = true;
      }
    } else {
      out += mapped.toLowerCase();
      lastSpace = false;
    }
  }
  return out.trim();
}

function noteMatchesSearch(note, labelsMap, query) {
  const nq = normalizeArabicSearch(query);
  if (!nq) return true;
  const tokens = nq.split(' ').filter(Boolean);
  const parts = [note.title || ''];
  if (!note.isLocked) {
    parts.push(note.body || '');
    if (Array.isArray(note.checklistItems)) {
      for (const item of note.checklistItems) parts.push(item.text || '');
    }
  }
  if (Array.isArray(note.labelIds)) {
    for (const lid of note.labelIds) {
      const lbl = labelsMap.get(lid);
      if (lbl && !lbl.deleted) parts.push(lbl.name || '');
    }
  }
  const haystack = normalizeArabicSearch(parts.join(' '));
  return tokens.every((tok) => haystack.includes(tok));
}

function extractHashtags(note) {
  const src = note.isLocked
    ? note.title || ''
    : [note.title || '', note.body || '', ...(note.checklistItems || []).map((i) => i.text || '')].join('\n');
  const seen = new Map();
  const re = /(?:^|[\s(\[{،؛])#([\p{L}\p{N}_-]{1,40})/gu;
  let m;
  while ((m = re.exec(src)) !== null) {
    const raw = m[1].replace(/[-_]+$/, '');
    const key = normalizeArabicSearch(raw);
    if (key && !seen.has(key)) seen.set(key, raw);
  }
  return Array.from(seen.values());
}

function stripMarkdownPreview(text) {
  if (!text) return '';
  return String(text)
    .split('\n')
    .map((line) =>
      line
        .trim()
        .replace(/^#{1,3}\s+/, '')
        .replace(/\*\*(.+?)\*\*/g, '$1')
        .replace(/__(.+?)__/g, '$1')
        .replace(/~~(.+?)~~/g, '$1')
        .replace(/`([^`]+)`/g, '$1')
        .replace(/\[\[([^\[\]\r\n]+)\]\]/g, '$1'),
    )
    .join('\n');
}

function escapeHtml(str) {
  return String(str)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function renderInlineMarkdownHtml(raw) {
  let s = escapeHtml(raw);
  // Inline code first
  s = s.replace(/`([^`\r\n]+)`/g, '<code class="md-code">$1</code>');
  // Bold & italic & strikethrough
  s = s.replace(/\*\*([^*\r\n]+?)\*\*/g, '<strong>$1</strong>');
  s = s.replace(/__([^_\r\n]+?)__/g, '<strong>$1</strong>');
  s = s.replace(/~~([^~\r\n]+?)~~/g, '<del>$1</del>');
  s = s.replace(/\*([^*\r\n]+?)\*/g, '<em>$1</em>');
  // [[Wiki Links]]
  s = s.replace(/\[\[([^\[\]\r\n]{1,120})\]\]/g, (_, title) => {
    const clean = title.trim();
    return `<button type="button" class="md-wiki" data-wiki="${escapeHtml(clean)}">${clean}</button>`;
  });
  // URLs
  s = s.replace(/(https?:\/\/[^\s<"]+)/gi, '<a class="md-link" href="$1" target="_blank" rel="noopener noreferrer">$1</a>');
  // #Hashtags
  s = s.replace(/(^|[\s(\[{،؛])#([\p{L}\p{N}_-]{1,40})/gu, (_, pre, tag) => {
    const clean = tag.replace(/[-_]+$/, '');
    return `${pre}<button type="button" class="md-tag" data-tag="${escapeHtml(clean)}">#${clean}</button>`;
  });
  return s;
}

function renderMarkdownHtml(body) {
  const lines = String(body || '').split(/\r?\n/);
  const parts = [];
  for (const rawLine of lines) {
    const tLine = rawLine.trim();
    if (!tLine) {
      parts.push('<div class="md-spacer"></div>');
      continue;
    }
    const h = tLine.match(/^(#{1,3})\s+(.+)$/);
    if (h) {
      const lvl = h[1].length;
      parts.push(`<div class="md-h md-h${lvl}">${renderInlineMarkdownHtml(h[2])}</div>`);
      continue;
    }
    const quote = tLine.match(/^>\s*(.+)$/);
    if (quote) {
      parts.push(`<div class="md-quote">${renderInlineMarkdownHtml(quote[1])}</div>`);
      continue;
    }
    const task = tLine.match(/^[-*•]\s+\[([ xX])\]\s+(.+)$/);
    if (task) {
      const done = task[1].toLowerCase() === 'x';
      parts.push(`<div class="md-bullet${done ? ' md-done' : ''}">${done ? '☑' : '☐'} ${renderInlineMarkdownHtml(task[2])}</div>`);
      continue;
    }
    const bullet = tLine.match(/^[-*•]\s+(.+)$/);
    if (bullet) {
      parts.push(`<div class="md-bullet"><span class="md-dot">•</span><span>${renderInlineMarkdownHtml(bullet[1])}</span></div>`);
      continue;
    }
    parts.push(`<p class="md-p">${renderInlineMarkdownHtml(rawLine)}</p>`);
  }
  return parts.join('');
}

function getChecklistProgress(items) {
  const valid = (Array.isArray(items) ? items : []).filter((i) => String(i.text || '').trim().length > 0);
  const total = valid.length;
  const completed = valid.filter((i) => i.isChecked).length;
  const pct = total > 0 ? Math.round((completed / total) * 100) : 0;
  return { completed, total, pct };
}

// ============================================================================
// State & Persistence
// ============================================================================

const prefs = loadPrefs();
const state = {
  lang: prefs.lang || (navigator.language?.startsWith('ar') ? 'ar' : 'en'),
  layout: prefs.layout || 'grid', // 'grid' (2-col masonry) | 'list'
  guestMode: !!prefs.guestMode,
  user: null,
  syncState: 'syncing',
  nav: 'notes', // 'notes' | 'pinned' | 'archive' | 'trash' | 'label:<id>'
  smartFilter: 'all', // 'all' | 'pinned' | 'checklists' | 'reminders' | 'locked' | 'tag:<tag>'
  searchQuery: '',
  notes: new Map(), // id -> note
  labels: new Map(), // id -> label
  unsubNotes: null,
  unsubLabels: null,
  // Quick capture draft state
  qcType: 'TEXT',
  qcColor: 'default',
  qcPinned: false,
  qcDraftItems: [],
  // Editor state
  editingNoteId: null,
  editorPreview: false,
  editorCompletedExpanded: true,
  editorSaveTimer: null,
  // Sticky Focus state
  stickyNoteId: null,
  stickyPipWindow: null,
  // PWA install prompt
  deferredInstallPrompt: null,
  // Reminder interval
  reminderTimer: null,
};

function loadPrefs() {
  try {
    return JSON.parse(localStorage.getItem(PREFS_STORAGE_KEY) || '{}');
  } catch {
    return {};
  }
}

function savePrefs() {
  try {
    localStorage.setItem(
      PREFS_STORAGE_KEY,
      JSON.stringify({
        lang: state.lang,
        layout: state.layout,
        guestMode: state.guestMode,
      }),
    );
  } catch {
    // ignore quota errors
  }
}

function loadLocalCache() {
  try {
    const parsed = JSON.parse(localStorage.getItem(LOCAL_STORAGE_KEY) || '{}');
    if (Array.isArray(parsed.labels)) {
      for (const l of parsed.labels) {
        if (l?.id) state.labels.set(l.id, normalizeLabelDoc(l.id, l));
      }
    }
    if (Array.isArray(parsed.notes)) {
      for (const n of parsed.notes) {
        if (n?.id) state.notes.set(n.id, normalizeNoteDoc(n.id, n));
      }
    }
  } catch {
    // ignore corrupt cache
  }
}

function saveLocalCache() {
  try {
    localStorage.setItem(
      LOCAL_STORAGE_KEY,
      JSON.stringify({
        labels: Array.from(state.labels.values()),
        notes: Array.from(state.notes.values()),
      }),
    );
  } catch {
    // ignore storage errors
  }
}

function t(key, ...args) {
  const dict = STRINGS[state.lang] || STRINGS.en;
  const val = dict[key] ?? STRINGS.en[key] ?? key;
  return typeof val === 'function' ? val(...args) : val;
}

function newId() {
  if (typeof crypto !== 'undefined' && crypto.randomUUID) return crypto.randomUUID();
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (c) => {
    const r = (Math.random() * 16) | 0;
    const v = c === 'x' ? r : (r & 0x3) | 0x8;
    return v.toString(16);
  });
}

function toEpochMs(val) {
  if (val == null) return 0;
  if (typeof val === 'number') return Math.max(0, Math.floor(val));
  if (typeof val === 'object' && typeof val.toMillis === 'function') return val.toMillis();
  const n = Number(val);
  return Number.isFinite(n) && n > 0 ? Math.floor(n) : 0;
}

function orderChecklistItems(items) {
  const clean = (Array.isArray(items) ? items : []).map((it, idx) => ({
    id: it.id || newId(),
    text: String(it.text || ''),
    isChecked: !!it.isChecked,
    position: typeof it.position === 'number' ? it.position : idx,
    updatedAtMs: toEpochMs(it.updatedAtMs) || Date.now(),
  }));
  const active = clean.filter((i) => !i.isChecked).sort((a, b) => a.position - b.position);
  const done = clean.filter((i) => i.isChecked).sort((a, b) => a.position - b.position);
  return [...active, ...done].map((item, idx) => ({ ...item, position: idx }));
}

function normalizeNoteDoc(docId, raw = {}) {
  const id = String(raw.id || docId).trim();
  const deleted = !!raw.deleted;
  const createdAtMs = toEpochMs(raw.createdAtMs || raw.createdAt) || Date.now();
  const updatedAtMs = Math.max(toEpochMs(raw.updatedAtMs || raw.updatedAt), createdAtMs);
  const validColor = NOTE_COLORS.some((c) => c.key === raw.colorKey) ? raw.colorKey : 'default';
  const type = String(raw.type || 'TEXT').toUpperCase() === 'CHECKLIST' ? 'CHECKLIST' : 'TEXT';
  const isTrashed = deleted || !!raw.isTrashed;
  const isArchived = !deleted && !isTrashed && !!raw.isArchived;
  const isPinned = !deleted && !isTrashed && !isArchived && !!raw.isPinned;
  const reminderMs = !deleted && !isTrashed && !isArchived ? toEpochMs(raw.reminderAtMs) || null : null;
  const validRepeats = new Set(['NONE', 'DAILY', 'WEEKLY', 'MONTHLY']);
  const rawRepeat = String(raw.reminderRepeat || 'NONE').toUpperCase();
  const reminderRepeat = reminderMs && validRepeats.has(rawRepeat) ? rawRepeat : 'NONE';

  return {
    id,
    title: deleted ? '' : String(raw.title || ''),
    body: deleted ? '' : String(raw.body || ''),
    type,
    colorKey: validColor,
    isPinned,
    isArchived,
    isTrashed,
    trashedAtMs: isTrashed && !deleted ? toEpochMs(raw.trashedAtMs) || updatedAtMs : null,
    createdAtMs,
    updatedAtMs,
    deleted,
    reminderAtMs: reminderMs,
    reminderRepeat,
    isPinnedToShade: !deleted && !isTrashed && !isArchived && !!raw.isPinnedToShade,
    isLocked: !deleted && !!raw.isLocked,
    labelIds: deleted
      ? []
      : Array.from(new Set((Array.isArray(raw.labelIds) ? raw.labelIds : []).filter(Boolean))).sort(),
    checklistItems: deleted || type !== 'CHECKLIST' ? [] : orderChecklistItems(raw.checklistItems),
  };
}

function normalizeLabelDoc(docId, raw = {}) {
  return {
    id: String(raw.id || docId).trim(),
    name: String(raw.name || '').trim(),
    updatedAtMs: toEpochMs(raw.updatedAtMs || raw.updatedAt) || Date.now(),
    deleted: !!raw.deleted,
  };
}

function shouldAcceptRemote(local, remote) {
  if (!local) return true;
  if (remote.updatedAtMs > local.updatedAtMs) return true;
  if (remote.updatedAtMs < local.updatedAtMs) return false;
  return remote.deleted && !local.deleted;
}

// ============================================================================
// Firestore Sync Layer (users/{uid}/notes & users/{uid}/labels)
// ============================================================================

async function persistNote(note) {
  const normalized = normalizeNoteDoc(note.id, note);
  state.notes.set(normalized.id, normalized);
  saveLocalCache();
  renderAll();
  if (state.user) {
    setSyncState(navigator.onLine ? 'syncing' : 'offline');
    try {
      const ref = doc(firestoreDb, 'users', state.user.uid, 'notes', normalized.id);
      await setDoc(ref, normalized, { merge: true });
      setSyncState(navigator.onLine ? 'synced' : 'offline');
    } catch (err) {
      console.warn('[SahlNotes] Failed to sync note:', err);
      setSyncState(navigator.onLine ? 'error' : 'offline');
    }
  }
}

async function persistLabel(label) {
  const normalized = normalizeLabelDoc(label.id, label);
  state.labels.set(normalized.id, normalized);
  saveLocalCache();
  renderAll();
  if (state.user) {
    setSyncState(navigator.onLine ? 'syncing' : 'offline');
    try {
      const ref = doc(firestoreDb, 'users', state.user.uid, 'labels', normalized.id);
      await setDoc(ref, normalized, { merge: true });
      setSyncState(navigator.onLine ? 'synced' : 'offline');
    } catch (err) {
      console.warn('[SahlNotes] Failed to sync label:', err);
      setSyncState(navigator.onLine ? 'error' : 'offline');
    }
  }
}

function attachFirestoreListeners(uid) {
  detachFirestoreListeners();
  setSyncState(navigator.onLine ? 'syncing' : 'offline');

  // Push any offline-created local records up to Firestore on initial sign-in merge
  const localNotesBeforeSync = Array.from(state.notes.values());
  const localLabelsBeforeSync = Array.from(state.labels.values());
  let initialLabelsMerged = false;
  let initialNotesMerged = false;

  const labelsCol = collection(firestoreDb, 'users', uid, 'labels');
  state.unsubLabels = onSnapshot(
    labelsCol,
    { includeMetadataChanges: true },
    (snap) => {
      const remoteIds = new Set();
      snap.forEach((d) => {
        remoteIds.add(d.id);
        const remote = normalizeLabelDoc(d.id, d.data());
        const local = state.labels.get(remote.id);
        if (shouldAcceptRemote(local, remote)) {
          state.labels.set(remote.id, remote);
        }
      });
      if (!initialLabelsMerged) {
        initialLabelsMerged = true;
        for (const local of localLabelsBeforeSync) {
          if (!local.deleted && !remoteIds.has(local.id)) {
            persistLabel(local);
          }
        }
      }
      saveLocalCache();
      setSyncState(snap.metadata.fromCache && !navigator.onLine ? 'offline' : 'synced');
      renderAll();
    },
    (err) => {
      console.warn('[SahlNotes] Labels listener error:', err);
      setSyncState(navigator.onLine ? 'error' : 'offline');
    },
  );

  const notesCol = collection(firestoreDb, 'users', uid, 'notes');
  state.unsubNotes = onSnapshot(
    notesCol,
    { includeMetadataChanges: true },
    (snap) => {
      const remoteIds = new Set();
      snap.forEach((d) => {
        remoteIds.add(d.id);
        const remote = normalizeNoteDoc(d.id, d.data());
        const local = state.notes.get(remote.id);
        if (shouldAcceptRemote(local, remote)) {
          state.notes.set(remote.id, remote);
        }
      });
      if (!initialNotesMerged) {
        initialNotesMerged = true;
        for (const local of localNotesBeforeSync) {
          if (!local.deleted && !remoteIds.has(local.id)) {
            persistNote(local);
          }
        }
        purgeExpiredTrash();
      }
      saveLocalCache();
      setSyncState(snap.metadata.fromCache && !navigator.onLine ? 'offline' : 'synced');
      renderAll();
      syncOpenEditorsWithRemote();
    },
    (err) => {
      console.warn('[SahlNotes] Notes listener error:', err);
      setSyncState(navigator.onLine ? 'error' : 'offline');
    },
  );
}

function detachFirestoreListeners() {
  if (state.unsubNotes) {
    state.unsubNotes();
    state.unsubNotes = null;
  }
  if (state.unsubLabels) {
    state.unsubLabels();
    state.unsubLabels = null;
  }
}

function purgeExpiredTrash() {
  const now = Date.now();
  for (const note of state.notes.values()) {
    if (!note.deleted && note.isTrashed) {
      const trashedAt = note.trashedAtMs || note.updatedAtMs;
      if (now - trashedAt >= TRASH_RETENTION_MS) {
        persistNote({
          ...note,
          deleted: true,
          isPinned: false,
          isArchived: false,
          isTrashed: true,
          reminderAtMs: null,
          reminderRepeat: 'NONE',
          updatedAtMs: now,
        });
      }
    }
  }
}

// ============================================================================
// DOM References
// ============================================================================

const $ = (id) => document.getElementById(id);

const els = {
  bootScreen: $('bootScreen'),
  authScreen: $('authScreen'),
  appShell: $('appShell'),
  authLangBtn: $('authLangBtn'),
  googleSignInBtn: $('googleSignInBtn'),
  offlineContinueBtn: $('offlineContinueBtn'),
  authError: $('authError'),
  sidebar: $('sidebar'),
  sidebarBackdrop: $('sidebarBackdrop'),
  closeSidebarBtn: $('closeSidebarBtn'),
  openSidebarBtn: $('openSidebarBtn'),
  syncPill: $('syncPill'),
  syncPillText: $('syncPillText'),
  countNotes: $('countNotes'),
  countPinned: $('countPinned'),
  countArchive: $('countArchive'),
  countTrash: $('countTrash'),
  labelsNavList: $('labelsNavList'),
  manageLabelsBtn: $('manageLabelsBtn'),
  installPwaBtn: $('installPwaBtn'),
  langToggleBtn: $('langToggleBtn'),
  userAvatar: $('userAvatar'),
  userName: $('userName'),
  userEmail: $('userEmail'),
  authActionBtn: $('authActionBtn'),
  viewTitle: $('viewTitle'),
  viewSubtitle: $('viewSubtitle'),
  searchInput: $('searchInput'),
  clearSearchBtn: $('clearSearchBtn'),
  layoutToggleBtn: $('layoutToggleBtn'),
  layoutIconSlot: $('layoutIconSlot'),
  layoutToggleLabel: $('layoutToggleLabel'),
  notifToggleBtn: $('notifToggleBtn'),
  notifLabel: $('notifLabel'),
  emptyTrashBtn: $('emptyTrashBtn'),
  quickCaptureSection: $('quickCaptureSection'),
  qcForm: $('qcForm'),
  qcTypeNoteBtn: $('qcTypeNoteBtn'),
  qcTypeListBtn: $('qcTypeListBtn'),
  qcTitle: $('qcTitle'),
  qcPinBtn: $('qcPinBtn'),
  qcBodyWrap: $('qcBodyWrap'),
  qcBody: $('qcBody'),
  qcListWrap: $('qcListWrap'),
  qcListItems: $('qcListItems'),
  qcNewItemInput: $('qcNewItemInput'),
  qcAddItemBtn: $('qcAddItemBtn'),
  qcColorDots: $('qcColorDots'),
  qcLabelSelect: $('qcLabelSelect'),
  qcClearBtn: $('qcClearBtn'),
  qcSaveBtn: $('qcSaveBtn'),
  smartFilterStrip: $('smartFilterStrip'),
  trashBanner: $('trashBanner'),
  pinnedSection: $('pinnedSection'),
  pinnedGrid: $('pinnedGrid'),
  othersSection: $('othersSection'),
  othersHeading: $('othersHeading'),
  othersGrid: $('othersGrid'),
  emptyState: $('emptyState'),
  emptyStateTitle: $('emptyStateTitle'),
  emptyStateHint: $('emptyStateHint'),
  editorModal: $('editorModal'),
  editorBackdrop: $('editorBackdrop'),
  editorCard: $('editorCard'),
  editorTitle: $('editorTitle'),
  editorPreviewBtn: $('editorPreviewBtn'),
  editorPinBtn: $('editorPinBtn'),
  editorPopoutBtn: $('editorPopoutBtn'),
  editorCloseBtn: $('editorCloseBtn'),
  editorBodyWrap: $('editorBodyWrap'),
  editorBody: $('editorBody'),
  editorMarkdownPreview: $('editorMarkdownPreview'),
  editorChecklistWrap: $('editorChecklistWrap'),
  editorChecklistHeader: $('editorChecklistHeader'),
  editorChecklistProgressFill: $('editorChecklistProgressFill'),
  editorChecklistProgressText: $('editorChecklistProgressText'),
  editorUncheckAllBtn: $('editorUncheckAllBtn'),
  editorChecklistActive: $('editorChecklistActive'),
  editorChecklistAddInput: $('editorChecklistAddInput'),
  editorChecklistAddBtn: $('editorChecklistAddBtn'),
  editorChecklistCompletedWrap: $('editorChecklistCompletedWrap'),
  editorChecklistCompletedToggle: $('editorChecklistCompletedToggle'),
  editorChecklistCompletedList: $('editorChecklistCompletedList'),
  editorReminderRow: $('editorReminderRow'),
  editorReminderInput: $('editorReminderInput'),
  editorReminderRepeat: $('editorReminderRepeat'),
  editorReminderClearBtn: $('editorReminderClearBtn'),
  editorLabelsRow: $('editorLabelsRow'),
  editorNewLabelInput: $('editorNewLabelInput'),
  editorAddLabelBtn: $('editorAddLabelBtn'),
  editorColorsBar: $('editorColorsBar'),
  editorMetaStamp: $('editorMetaStamp'),
  editorConvertBtn: $('editorConvertBtn'),
  editorCopyBtn: $('editorCopyBtn'),
  editorArchiveBtn: $('editorArchiveBtn'),
  editorTrashBtn: $('editorTrashBtn'),
  editorRestoreBtn: $('editorRestoreBtn'),
  editorDeleteForeverBtn: $('editorDeleteForeverBtn'),
  stickyFocusOverlay: $('stickyFocusOverlay'),
  stickyFocusCard: $('stickyFocusCard'),
  stickyFocusTitle: $('stickyFocusTitle'),
  stickyFocusBody: $('stickyFocusBody'),
  stickyFocusListWrap: $('stickyFocusListWrap'),
  stickyFocusList: $('stickyFocusList'),
  stickyFocusAddInput: $('stickyFocusAddInput'),
  stickyFocusPinBtn: $('stickyFocusPinBtn'),
  stickyFocusPopWindowBtn: $('stickyFocusPopWindowBtn'),
  stickyFocusCloseBtn: $('stickyFocusCloseBtn'),
  labelsModal: $('labelsModal'),
  labelsBackdrop: $('labelsBackdrop'),
  closeLabelsModalBtn: $('closeLabelsModalBtn'),
  newLabelModalInput: $('newLabelModalInput'),
  createLabelModalBtn: $('createLabelModalBtn'),
  labelsModalList: $('labelsModalList'),
  toastHost: $('toastHost'),
};

// ============================================================================
// UI Helpers, i18n, Sync Pill & Toasts
// ============================================================================

function showToast(msg) {
  const el = document.createElement('div');
  el.className = 'toast';
  el.textContent = msg;
  els.toastHost.appendChild(el);
  setTimeout(() => {
    el.style.opacity = '0';
    el.style.transition = 'opacity 0.25s';
    setTimeout(() => el.remove(), 260);
  }, 2400);
}

function setSyncState(mode) {
  state.syncState = mode;
  els.syncPill.dataset.state = mode;
  const map = {
    syncing: 'syncSyncing',
    synced: 'syncSynced',
    offline: 'syncOffline',
    local: 'syncLocal',
    error: 'syncError',
  };
  els.syncPillText.textContent = t(map[mode] || 'syncSyncing');
}

function applyLanguage() {
  const isAr = state.lang === 'ar';
  document.documentElement.lang = state.lang;
  document.documentElement.dir = isAr ? 'rtl' : 'ltr';
  document.title = isAr ? 'سهل للملاحظات — SahlNotes' : 'SahlNotes — سهل للملاحظات';

  document.querySelectorAll('[data-i18n]').forEach((el) => {
    const key = el.getAttribute('data-i18n');
    const val = t(key);
    if (typeof val === 'string') el.textContent = val;
  });

  els.authLangBtn.textContent = t('switchLang');
  els.searchInput.placeholder = t('searchPlaceholder');
  els.qcTitle.placeholder = t('qcTitlePlaceholder');
  els.qcBody.placeholder = t('qcBodyPlaceholder');
  els.qcNewItemInput.placeholder = t('qcItemPlaceholder');
  els.editorTitle.placeholder = isAr ? 'العنوان' : 'Title';
  els.editorBody.placeholder = isAr ? 'ابدأ بالكتابة…' : 'Start writing…';
  els.editorChecklistAddInput.placeholder = isAr ? 'إضافة عنصر…' : 'Add item…';
  els.editorNewLabelInput.placeholder = isAr ? 'تصنيف جديد…' : 'New label…';
  els.newLabelModalInput.placeholder = isAr ? 'إنشاء تصنيف جديد…' : 'Create new label…';
  els.stickyFocusPopWindowBtn.title = t('popoutTitle');
  els.editorPopoutBtn.title = t('popoutTitle');

  setSyncState(state.syncState);
  updateLayoutButton();
  updateNotificationButton();
  renderUserCard();
  renderAll();
}

function updateLayoutButton() {
  const isGrid = state.layout === 'grid';
  els.layoutIconSlot.innerHTML = isGrid
    ? `<svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="3" width="7" height="9" rx="1.5"/><rect x="14" y="3" width="7" height="5" rx="1.5"/><rect x="14" y="12" width="7" height="9" rx="1.5"/><rect x="3" y="16" width="7" height="5" rx="1.5"/></svg>`
    : `<svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><line x1="4" y1="6" x2="20" y2="6"/><line x1="4" y1="12" x2="20" y2="12"/><line x1="4" y1="18" x2="20" y2="18"/></svg>`;
  els.layoutToggleLabel.textContent = isGrid ? t('gridLabel') : t('listLabel');
  els.pinnedGrid.classList.toggle('list-mode', !isGrid);
  els.othersGrid.classList.toggle('list-mode', !isGrid);
}

function updateNotificationButton() {
  if (typeof Notification === 'undefined') {
    els.notifToggleBtn.classList.add('hidden');
    return;
  }
  const perm = Notification.permission;
  els.notifToggleBtn.setAttribute('aria-pressed', perm === 'granted' ? 'true' : 'false');
  els.notifLabel.textContent =
    perm === 'granted' ? t('alertsOn') : perm === 'denied' ? t('alertsBlocked') : t('alertsOff');
}

function renderUserCard() {
  if (state.user) {
    const name = state.user.displayName || state.user.email?.split('@')[0] || 'User';
    els.userName.textContent = name;
    els.userEmail.textContent = state.user.email || '';
    els.userAvatar.textContent = name.charAt(0).toUpperCase();
    els.authActionBtn.title = t('signOutTitle');
    els.authActionBtn.setAttribute('aria-label', t('signOutTitle'));
  } else {
    els.userName.textContent = t('offlineUserTitle');
    els.userEmail.textContent = t('offlineUserSub');
    els.userAvatar.textContent = 'S';
    els.authActionBtn.title = t('signInTitle');
    els.authActionBtn.setAttribute('aria-label', t('signInTitle'));
  }
}

// ============================================================================
// Rendering: Sidebar, Quick-Capture, Masonry Grid & Cards
// ============================================================================

function getActiveLabels() {
  return Array.from(state.labels.values())
    .filter((l) => !l.deleted && l.name)
    .sort((a, b) => a.name.localeCompare(b.name));
}

function renderAll() {
  renderSidebarCountsAndLabels();
  renderQuickCaptureMeta();
  renderSmartFilterStrip();
  renderNotesView();
}

function renderSmartFilterStrip() {
  const show = state.nav === 'notes';
  els.smartFilterStrip.classList.toggle('hidden', !show);
  if (!show) return;
  els.smartFilterStrip.innerHTML = '';

  const chips = [
    { id: 'all', label: t('filterAll') },
    { id: 'pinned', label: t('filterPinned') },
    { id: 'checklists', label: t('filterChecklists') },
    { id: 'reminders', label: t('filterReminders') },
    { id: 'locked', label: t('filterLocked') },
  ];

  if (state.smartFilter.startsWith('tag:')) {
    const tag = state.smartFilter.slice(4);
    const activeChip = document.createElement('button');
    activeChip.type = 'button';
    activeChip.className = 'smart-chip active';
    activeChip.textContent = `#${tag} ×`;
    activeChip.addEventListener('click', () => {
      state.smartFilter = 'all';
      renderAll();
    });
    els.smartFilterStrip.appendChild(activeChip);
  }

  for (const c of chips) {
    const btn = document.createElement('button');
    btn.type = 'button';
    btn.className = `smart-chip${state.smartFilter === c.id ? ' active' : ''}`;
    btn.textContent = c.label;
    btn.addEventListener('click', () => {
      state.smartFilter = c.id;
      renderAll();
    });
    els.smartFilterStrip.appendChild(btn);
  }
}

function renderSidebarCountsAndLabels() {
  const all = Array.from(state.notes.values()).filter((n) => !n.deleted);
  const active = all.filter((n) => !n.isTrashed && !n.isArchived);
  const pinned = active.filter((n) => n.isPinned);
  const archived = all.filter((n) => !n.isTrashed && n.isArchived);
  const trashed = all.filter((n) => n.isTrashed);

  els.countNotes.textContent = active.length ? String(active.length) : '';
  els.countPinned.textContent = pinned.length ? String(pinned.length) : '';
  els.countArchive.textContent = archived.length ? String(archived.length) : '';
  els.countTrash.textContent = trashed.length ? String(trashed.length) : '';

  document.querySelectorAll('.nav-item[data-nav]').forEach((btn) => {
    btn.classList.toggle('active', btn.dataset.nav === state.nav);
  });

  const activeLabels = getActiveLabels();
  els.labelsNavList.innerHTML = '';
  for (const label of activeLabels) {
    const count = active.filter((n) => n.labelIds.includes(label.id)).length;
    const navKey = `label:${label.id}`;
    const btn = document.createElement('button');
    btn.type = 'button';
    btn.className = `nav-item${state.nav === navKey ? ' active' : ''}`;
    btn.innerHTML = `
      <span class="nav-icon">
        <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
          <path d="M20.59 13.41l-7.17 7.17a2 2 0 0 1-2.83 0L2 12V2h10l8.59 8.59a2 2 0 0 1 0 2.82z"/>
          <line x1="7" y1="7" x2="7.01" y2="7"/>
        </svg>
      </span>
      <span class="nav-label" dir="auto"></span>
      <span class="nav-count">${count || ''}</span>
    `;
    btn.querySelector('.nav-label').textContent = label.name;
    btn.addEventListener('click', () => {
      state.nav = navKey;
      closeMobileSidebar();
      renderAll();
    });
    els.labelsNavList.appendChild(btn);
  }
}

function renderColorDots(container, selectedKey, onSelect) {
  container.innerHTML = '';
  for (const c of NOTE_COLORS) {
    const btn = document.createElement('button');
    btn.type = 'button';
    btn.className = `color-dot${selectedKey === c.key ? ' selected' : ''}`;
    btn.style.backgroundColor = c.swatch;
    btn.title = state.lang === 'ar' ? c.ar : c.en;
    btn.setAttribute('aria-label', btn.title);
    btn.addEventListener('click', () => onSelect(c.key));
    container.appendChild(btn);
  }
}

function renderQuickCaptureMeta() {
  const showQuickCapture = state.nav !== 'archive' && state.nav !== 'trash';
  els.quickCaptureSection.classList.toggle('hidden', !showQuickCapture);
  els.qcForm.dataset.color = state.qcColor;
  els.qcTypeNoteBtn.classList.toggle('active', state.qcType === 'TEXT');
  els.qcTypeListBtn.classList.toggle('active', state.qcType === 'CHECKLIST');
  els.qcBodyWrap.classList.toggle('hidden', state.qcType !== 'TEXT');
  els.qcListWrap.classList.toggle('hidden', state.qcType !== 'CHECKLIST');
  els.qcPinBtn.setAttribute('aria-pressed', state.qcPinned ? 'true' : 'false');

  renderColorDots(els.qcColorDots, state.qcColor, (key) => {
    state.qcColor = key;
    renderQuickCaptureMeta();
  });

  const prevVal = els.qcLabelSelect.value;
  els.qcLabelSelect.innerHTML = `<option value="">${t('noLabel')}</option>`;
  for (const label of getActiveLabels()) {
    const opt = document.createElement('option');
    opt.value = label.id;
    opt.textContent = label.name;
    els.qcLabelSelect.appendChild(opt);
  }
  if (state.nav.startsWith('label:')) {
    els.qcLabelSelect.value = state.nav.slice(6);
  } else if (prevVal && state.labels.has(prevVal) && !state.labels.get(prevVal).deleted) {
    els.qcLabelSelect.value = prevVal;
  }

  // Draft checklist items
  els.qcListItems.innerHTML = '';
  state.qcDraftItems.forEach((text, idx) => {
    const row = document.createElement('div');
    row.className = 'qc-draft-item';
    const span = document.createElement('span');
    span.dir = 'auto';
    span.textContent = text;
    const del = document.createElement('button');
    del.type = 'button';
    del.className = 'icon-btn-xs';
    del.textContent = '×';
    del.addEventListener('click', () => {
      state.qcDraftItems.splice(idx, 1);
      renderQuickCaptureMeta();
    });
    row.append(span, del);
    els.qcListItems.appendChild(row);
  });
}

function renderNotesView() {
  const all = Array.from(state.notes.values()).filter((n) => !n.deleted);
  let baseList = [];
  let title = t('navNotes');

  if (state.nav === 'notes') {
    baseList = all.filter((n) => !n.isTrashed && !n.isArchived);
    if (state.smartFilter === 'pinned') baseList = baseList.filter((n) => n.isPinned);
    else if (state.smartFilter === 'checklists') baseList = baseList.filter((n) => n.type === 'CHECKLIST');
    else if (state.smartFilter === 'reminders') baseList = baseList.filter((n) => !!n.reminderAtMs);
    else if (state.smartFilter === 'locked') baseList = baseList.filter((n) => !!n.isLocked);
    else if (state.smartFilter.startsWith('tag:')) {
      const targetTag = normalizeArabicSearch(state.smartFilter.slice(4));
      baseList = baseList.filter((n) => extractHashtags(n).some((tg) => normalizeArabicSearch(tg) === targetTag));
    }
    title = t('navNotes');
  } else if (state.nav === 'pinned') {
    baseList = all.filter((n) => !n.isTrashed && !n.isArchived && n.isPinned);
    title = t('navPinned');
  } else if (state.nav === 'archive') {
    baseList = all.filter((n) => !n.isTrashed && n.isArchived);
    title = t('navArchive');
  } else if (state.nav === 'trash') {
    baseList = all.filter((n) => n.isTrashed);
    title = t('navTrash');
  } else if (state.nav.startsWith('label:')) {
    const labelId = state.nav.slice(6);
    const lbl = state.labels.get(labelId);
    if (!lbl || lbl.deleted) {
      state.nav = 'notes';
      return renderNotesView();
    }
    title = lbl.name;
    baseList = all.filter((n) => !n.isTrashed && !n.isArchived && n.labelIds.includes(labelId));
  }

  const filtered = baseList
    .filter((n) => noteMatchesSearch(n, state.labels, state.searchQuery))
    .sort((a, b) => b.updatedAtMs - a.updatedAtMs);

  els.viewTitle.textContent = title;
  els.viewSubtitle.textContent = t('notesCountSub', filtered.length);
  els.trashBanner.classList.toggle('hidden', state.nav !== 'trash');
  els.emptyTrashBtn.classList.toggle('hidden', state.nav !== 'trash' || filtered.length === 0);

  const splitPinned = state.nav === 'notes' || state.nav.startsWith('label:');
  const pinnedList = splitPinned ? filtered.filter((n) => n.isPinned) : [];
  const otherList = splitPinned ? filtered.filter((n) => !n.isPinned) : filtered;

  els.pinnedGrid.innerHTML = '';
  els.othersGrid.innerHTML = '';

  if (filtered.length === 0) {
    els.pinnedSection.classList.add('hidden');
    els.othersSection.classList.add('hidden');
    els.emptyState.classList.remove('hidden');
    if (state.searchQuery.trim()) {
      els.emptyStateTitle.textContent = t('emptySearchTitle');
      els.emptyStateHint.textContent = t('emptySearchHint');
    } else if (state.nav === 'pinned') {
      els.emptyStateTitle.textContent = t('emptyPinnedTitle');
      els.emptyStateHint.textContent = t('emptyPinnedHint');
    } else if (state.nav === 'archive') {
      els.emptyStateTitle.textContent = t('emptyArchiveTitle');
      els.emptyStateHint.textContent = t('emptyArchiveHint');
    } else if (state.nav === 'trash') {
      els.emptyStateTitle.textContent = t('emptyTrashTitle');
      els.emptyStateHint.textContent = t('emptyTrashHint');
    } else {
      els.emptyStateTitle.textContent = t('emptyNotesTitle');
      els.emptyStateHint.textContent = t('emptyNotesHint');
    }
    return;
  }

  els.emptyState.classList.add('hidden');
  els.pinnedSection.classList.toggle('hidden', pinnedList.length === 0);
  els.othersSection.classList.toggle('hidden', otherList.length === 0);
  els.othersHeading.classList.toggle('hidden', pinnedList.length === 0);

  for (const note of pinnedList) {
    els.pinnedGrid.appendChild(createNoteCard(note));
  }
  for (const note of otherList) {
    els.othersGrid.appendChild(createNoteCard(note));
  }
}

function createNoteCard(note) {
  const card = document.createElement('article');
  card.className = 'note-card';
  card.dataset.color = note.colorKey || 'default';
  card.addEventListener('click', () => openNoteEditor(note.id));

  // Header
  if (note.title || note.isPinned) {
    const header = document.createElement('div');
    header.className = 'note-card-header';
    const h3 = document.createElement('h3');
    h3.className = 'note-card-title';
    h3.dir = 'auto';
    h3.textContent = note.title || '';
    header.appendChild(h3);
    if (note.isPinned && !note.isTrashed && !note.isArchived) {
      const pinBadge = document.createElement('span');
      pinBadge.className = 'note-pin-badge';
      pinBadge.innerHTML = `<svg viewBox="0 0 24 24" width="15" height="15" fill="currentColor"><path d="M16 3a1 1 0 0 1 .117 1.993L16 5v4.764l1.894 3.789A1 1 0 0 1 17 15h-4v5a1 1 0 0 1-1.993.117L11 20v-5H7a1 1 0 0 1-.894-1.447L8 9.764V5a1 1 0 0 1-.117-1.993L8 3h8z"/></svg>`;
      header.appendChild(pinBadge);
    }
    card.appendChild(header);
  }

  // Body or Checklist (or Locked placeholder)
  if (note.isLocked) {
    const lockedBox = document.createElement('div');
    lockedBox.className = 'locked-card-placeholder';
    lockedBox.textContent = t('lockedPreview');
    card.appendChild(lockedBox);
  } else if (note.type === 'CHECKLIST') {
    const listWrap = document.createElement('div');
    listWrap.className = 'note-card-checklist';
    const progress = getChecklistProgress(note.checklistItems);
    if (progress.total > 0) {
      const progRow = document.createElement('div');
      progRow.className = 'checklist-progress-row compact';
      progRow.innerHTML = `
        <div class="checklist-progress-track">
          <div class="checklist-progress-fill${progress.pct === 100 ? ' complete' : ''}" style="width:${progress.pct}%"></div>
        </div>
        <span class="checklist-progress-text">${progress.completed}/${progress.total}</span>
      `;
      listWrap.appendChild(progRow);
    }
    const ordered = orderChecklistItems(note.checklistItems);
    const activeItems = ordered.filter((i) => !i.isChecked);
    const doneItems = ordered.filter((i) => i.isChecked);
    const preview = activeItems.slice(0, 6);

    for (const item of preview) {
      const row = document.createElement('label');
      row.className = `card-check-row${item.isChecked ? ' checked' : ''}`;
      row.addEventListener('click', (e) => e.stopPropagation());
      const cb = document.createElement('input');
      cb.type = 'checkbox';
      cb.checked = item.isChecked;
      cb.disabled = note.isTrashed;
      cb.addEventListener('change', () => toggleCardChecklistItem(note.id, item.id));
      const span = document.createElement('span');
      span.dir = 'auto';
      span.textContent = item.text;
      row.append(cb, span);
      listWrap.appendChild(row);
    }
    if (doneItems.length > 0) {
      const more = document.createElement('div');
      more.className = 'card-more-hint';
      more.textContent = t('moreCompleted', doneItems.length);
      listWrap.appendChild(more);
    }
    card.appendChild(listWrap);
  } else if (note.body) {
    const p = document.createElement('p');
    p.className = 'note-card-body';
    p.dir = 'auto';
    p.textContent = stripMarkdownPreview(note.body);
    card.appendChild(p);
  }

  // Chips (Reminder + #Hashtags + Labels)
  const validLabels = note.labelIds
    .map((id) => state.labels.get(id))
    .filter((l) => l && !l.deleted);
  const hashtags = extractHashtags(note);
  if (note.reminderAtMs || validLabels.length > 0 || hashtags.length > 0) {
    const chips = document.createElement('div');
    chips.className = 'note-card-chips';
    if (note.reminderAtMs && !note.isTrashed && !note.isArchived) {
      const rChip = document.createElement('span');
      rChip.className = 'note-chip reminder-chip';
      rChip.textContent = formatShortDateTime(note.reminderAtMs);
      chips.appendChild(rChip);
    }
    for (const tag of hashtags.slice(0, 3)) {
      const hChip = document.createElement('button');
      hChip.type = 'button';
      hChip.className = 'note-chip hashtag-chip';
      hChip.dir = 'auto';
      hChip.textContent = `#${tag}`;
      hChip.addEventListener('click', (e) => {
        e.stopPropagation();
        state.nav = 'notes';
        state.smartFilter = `tag:${tag}`;
        renderAll();
      });
      chips.appendChild(hChip);
    }
    for (const lbl of validLabels.slice(0, 4)) {
      const lChip = document.createElement('span');
      lChip.className = 'note-chip';
      lChip.dir = 'auto';
      lChip.textContent = lbl.name;
      chips.appendChild(lChip);
    }
    card.appendChild(chips);
  }

  // Footer quick action bar
  const actions = document.createElement('div');
  actions.className = 'note-card-actions';
  actions.addEventListener('click', (e) => e.stopPropagation());

  const grp = document.createElement('div');
  grp.className = 'card-action-group';

  if (note.isTrashed) {
    const restoreBtn = makeMiniBtn(t('restore'), 'mint-chip', () => restoreNote(note.id));
    const delBtn = makeMiniBtn(t('deleteForever'), 'danger-chip', () => deleteNoteForever(note.id));
    grp.append(restoreBtn, delBtn);
  } else {
    const pinBtn = makeIconBtn(
      note.isPinned ? 'Unpin' : 'Pin',
      `<svg viewBox="0 0 24 24" width="15" height="15" fill="${note.isPinned ? 'currentColor' : 'none'}" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 17v5"/><path d="M9 10.76a2 2 0 0 1-1.11 1.79l-1.78.9A2 2 0 0 0 5 15.24V16h14v-.76a2 2 0 0 0-1.11-1.79l-1.78-.9A2 2 0 0 1 15 10.76V7a1 1 0 0 1 1-1 2 2 0 0 0 0-4H8a2 2 0 0 0 0 4 1 1 0 0 1 1 1z"/></svg>`,
      () => togglePinNote(note.id),
      note.isPinned,
    );
    const popBtn = makeIconBtn(
      t('popoutTitle'),
      `<svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6"/><polyline points="15 3 21 3 21 9"/><line x1="10" y1="14" x2="21" y2="3"/></svg>`,
      () => openStickyFocus(note.id, false),
    );
    const archBtn = makeIconBtn(
      note.isArchived ? t('unarchive') : t('archive'),
      `<svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="21 8 21 21 3 21 3 8"/><rect x="1" y="3" width="22" height="5" rx="1"/><line x1="10" y1="12" x2="14" y2="12"/></svg>`,
      () => toggleArchiveNote(note.id),
    );
    const trashBtn = makeIconBtn(
      t('delete'),
      `<svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="3 6 5 6 21 6"/><path d="M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6"/></svg>`,
      () => moveNoteToTrash(note.id),
    );
    grp.append(pinBtn, popBtn, archBtn, trashBtn);
  }

  const timeEl = document.createElement('span');
  timeEl.className = 'note-card-time';
  timeEl.textContent = formatShortDateTime(note.updatedAtMs);
  actions.append(grp, timeEl);
  card.appendChild(actions);

  return card;
}

function makeIconBtn(title, svg, onClick, pressed = false) {
  const btn = document.createElement('button');
  btn.type = 'button';
  btn.className = 'icon-btn-sm';
  btn.title = title;
  btn.setAttribute('aria-label', title);
  if (pressed) btn.setAttribute('aria-pressed', 'true');
  btn.innerHTML = svg;
  btn.addEventListener('click', onClick);
  return btn;
}

function makeMiniBtn(label, extraClass, onClick) {
  const btn = document.createElement('button');
  btn.type = 'button';
  btn.className = `chip-btn ${extraClass}`;
  btn.textContent = label;
  btn.addEventListener('click', onClick);
  return btn;
}

function formatShortDateTime(ms) {
  if (!ms) return '';
  const d = new Date(ms);
  const locale = state.lang === 'ar' ? 'ar-EG' : 'en-US';
  return d.toLocaleString(locale, { month: 'short', day: 'numeric', hour: 'numeric', minute: '2-digit' });
}

// ============================================================================
// Note CRUD Actions
// ============================================================================

async function handleQuickCaptureSubmit(e) {
  e.preventDefault();
  const title = els.qcTitle.value.trim();
  const body = els.qcBody.value.trim();
  const pendingItem = els.qcNewItemInput.value.trim();
  const items = [...state.qcDraftItems];
  if (state.qcType === 'CHECKLIST' && pendingItem) items.push(pendingItem);

  if (state.qcType === 'TEXT' && !title && !body) return;
  if (state.qcType === 'CHECKLIST' && !title && items.length === 0) return;

  const now = Date.now();
  const labelId = els.qcLabelSelect.value;
  const note = {
    id: newId(),
    title,
    body: state.qcType === 'TEXT' ? body : '',
    type: state.qcType,
    colorKey: state.qcColor,
    isPinned: state.qcPinned || state.nav === 'pinned',
    isArchived: false,
    isTrashed: false,
    trashedAtMs: null,
    createdAtMs: now,
    updatedAtMs: now,
    deleted: false,
    reminderAtMs: null,
    reminderRepeat: 'NONE',
    isPinnedToShade: false,
    labelIds: labelId ? [labelId] : [],
    checklistItems:
      state.qcType === 'CHECKLIST'
        ? items.map((text, idx) => ({ id: newId(), text, isChecked: false, position: idx, updatedAtMs: now }))
        : [],
  };

  resetQuickCapture();
  await persistNote(note);
  showToast(t('savedToast'));
}

function resetQuickCapture() {
  els.qcTitle.value = '';
  els.qcBody.value = '';
  els.qcNewItemInput.value = '';
  state.qcDraftItems = [];
  state.qcPinned = false;
  state.qcColor = 'default';
  renderQuickCaptureMeta();
}

async function toggleCardChecklistItem(noteId, itemId) {
  const note = state.notes.get(noteId);
  if (!note || note.isTrashed) return;
  const now = Date.now();
  const nextItems = orderChecklistItems(
    note.checklistItems.map((it) =>
      it.id === itemId ? { ...it, isChecked: !it.isChecked, updatedAtMs: now } : it,
    ),
  );
  await persistNote({ ...note, checklistItems: nextItems, updatedAtMs: now });
}

async function togglePinNote(noteId) {
  const note = state.notes.get(noteId);
  if (!note || note.isTrashed) return;
  const nextPinned = !note.isPinned;
  await persistNote({
    ...note,
    isPinned: nextPinned,
    isArchived: nextPinned ? false : note.isArchived,
    updatedAtMs: Date.now(),
  });
}

async function toggleArchiveNote(noteId) {
  const note = state.notes.get(noteId);
  if (!note || note.isTrashed) return;
  const nextArchived = !note.isArchived;
  await persistNote({
    ...note,
    isArchived: nextArchived,
    isPinned: nextArchived ? false : note.isPinned,
    reminderAtMs: nextArchived ? null : note.reminderAtMs,
    reminderRepeat: nextArchived ? 'NONE' : note.reminderRepeat,
    updatedAtMs: Date.now(),
  });
  showToast(nextArchived ? t('archivedToast') : t('unarchivedToast'));
}

async function moveNoteToTrash(noteId) {
  const note = state.notes.get(noteId);
  if (!note) return;
  const now = Date.now();
  await persistNote({
    ...note,
    isTrashed: true,
    trashedAtMs: now,
    isPinned: false,
    isArchived: false,
    reminderAtMs: null,
    reminderRepeat: 'NONE',
    isPinnedToShade: false,
    updatedAtMs: now,
  });
  if (state.editingNoteId === noteId) closeNoteEditor();
  if (state.stickyNoteId === noteId) closeStickyFocus();
  showToast(t('trashedToast'));
}

async function restoreNote(noteId) {
  const note = state.notes.get(noteId);
  if (!note) return;
  await persistNote({
    ...note,
    isTrashed: false,
    trashedAtMs: null,
    updatedAtMs: Date.now(),
  });
  showToast(t('restoredToast'));
}

async function deleteNoteForever(noteId) {
  const note = state.notes.get(noteId);
  if (!note) return;
  if (!confirm(t('confirmDeleteForever'))) return;
  await persistNote({
    ...note,
    deleted: true,
    isTrashed: true,
    isPinned: false,
    isArchived: false,
    reminderAtMs: null,
    reminderRepeat: 'NONE',
    updatedAtMs: Date.now(),
  });
  if (state.editingNoteId === noteId) closeNoteEditor();
  showToast(t('deletedForeverToast'));
}

async function emptyTrash() {
  if (!confirm(t('confirmEmptyTrash'))) return;
  const now = Date.now();
  const trashed = Array.from(state.notes.values()).filter((n) => !n.deleted && n.isTrashed);
  for (const n of trashed) {
    await persistNote({
      ...n,
      deleted: true,
      isTrashed: true,
      isPinned: false,
      isArchived: false,
      reminderAtMs: null,
      reminderRepeat: 'NONE',
      updatedAtMs: now,
    });
  }
  showToast(t('trashEmptiedToast'));
}

// ============================================================================
// Note Editor Modal
// ============================================================================

function openNoteEditor(noteId) {
  const note = state.notes.get(noteId);
  if (!note || note.deleted) return;
  if (note.isLocked && !confirm(t('confirmOpenLocked'))) return;
  state.editingNoteId = noteId;
  state.editorPreview = false;
  state.editorCompletedExpanded = true;
  els.editorModal.classList.remove('hidden');
  populateEditor(note);
}

function closeNoteEditor() {
  if (state.editorSaveTimer) {
    clearTimeout(state.editorSaveTimer);
    state.editorSaveTimer = null;
    flushEditorChanges();
  }
  state.editingNoteId = null;
  els.editorModal.classList.add('hidden');
}

function syncOpenEditorsWithRemote() {
  if (state.editingNoteId && !state.editorSaveTimer) {
    const note = state.notes.get(state.editingNoteId);
    if (!note || note.deleted) {
      closeNoteEditor();
    } else if (document.activeElement !== els.editorTitle && document.activeElement !== els.editorBody) {
      populateEditor(note);
    }
  }
  if (state.stickyNoteId) {
    const sn = state.notes.get(state.stickyNoteId);
    if (!sn || sn.deleted) {
      closeStickyFocus();
    } else if (document.activeElement !== els.stickyFocusTitle && document.activeElement !== els.stickyFocusBody) {
      populateStickyFocus(sn);
    }
  }
}

function populateEditor(note) {
  els.editorCard.dataset.color = note.colorKey || 'default';
  els.editorTitle.value = note.title || '';
  els.editorTitle.readOnly = note.isTrashed;
  els.editorBody.value = note.body || '';
  els.editorBody.readOnly = note.isTrashed;

  els.editorPinBtn.setAttribute('aria-pressed', note.isPinned ? 'true' : 'false');
  els.editorPinBtn.classList.toggle('hidden', note.isTrashed);
  els.editorPopoutBtn.classList.toggle('hidden', note.isTrashed);

  const isList = note.type === 'CHECKLIST';
  els.editorPreviewBtn.classList.toggle('hidden', isList);
  els.editorPreviewBtn.setAttribute('aria-pressed', state.editorPreview ? 'true' : 'false');
  els.editorPreviewBtn.title = state.editorPreview ? t('markdownEdit') : t('markdownPreview');
  els.editorBodyWrap.classList.toggle('hidden', isList);
  els.editorChecklistWrap.classList.toggle('hidden', !isList);
  if (isList) {
    renderEditorChecklist(note);
  } else {
    els.editorBody.classList.toggle('hidden', state.editorPreview);
    els.editorMarkdownPreview.classList.toggle('hidden', !state.editorPreview);
    if (state.editorPreview) {
      els.editorMarkdownPreview.innerHTML = renderMarkdownHtml(els.editorBody.value);
    }
  }

  els.editorConvertBtn.textContent = isList ? t('convertToText') : t('convertToChecklist');
  els.editorConvertBtn.classList.toggle('hidden', note.isTrashed);
  els.editorArchiveBtn.textContent = note.isArchived ? t('unarchive') : t('archive');
  els.editorArchiveBtn.classList.toggle('hidden', note.isTrashed);
  els.editorTrashBtn.classList.toggle('hidden', note.isTrashed);
  els.editorRestoreBtn.classList.toggle('hidden', !note.isTrashed);
  els.editorDeleteForeverBtn.classList.toggle('hidden', !note.isTrashed);

  // Reminder
  els.editorReminderRow.classList.toggle('hidden', note.isTrashed || note.isArchived);
  els.editorReminderInput.value = note.reminderAtMs ? toLocalDateTimeInputValue(note.reminderAtMs) : '';
  els.editorReminderRepeat.value = note.reminderRepeat || 'NONE';
  els.editorReminderClearBtn.classList.toggle('hidden', !note.reminderAtMs);

  // Labels
  renderEditorLabels(note);

  // Colors
  renderColorDots(els.editorColorsBar, note.colorKey, (key) => {
    if (note.isTrashed) return;
    const current = state.notes.get(note.id);
    if (current) {
      persistNote({ ...current, colorKey: key, updatedAtMs: Date.now() });
      els.editorCard.dataset.color = key;
      renderColorDots(els.editorColorsBar, key, () => {});
      populateEditor(state.notes.get(note.id));
    }
  });

  els.editorMetaStamp.textContent = `${t('editedPrefix')} ${formatShortDateTime(note.updatedAtMs)}`;
  if (typeof updateEditorWordStatsAndBacklinks === 'function') {
    updateEditorWordStatsAndBacklinks(note);
  }
}

function renderEditorChecklist(note) {
  const ordered = orderChecklistItems(note.checklistItems);
  const active = ordered.filter((i) => !i.isChecked);
  const completed = ordered.filter((i) => i.isChecked);
  const progress = getChecklistProgress(ordered);

  els.editorChecklistHeader.classList.toggle('hidden', progress.total === 0);
  if (progress.total > 0) {
    els.editorChecklistProgressFill.style.width = `${progress.pct}%`;
    els.editorChecklistProgressFill.classList.toggle('complete', progress.pct === 100);
    els.editorChecklistProgressText.textContent = `${progress.completed}/${progress.total}`;
    els.editorUncheckAllBtn.classList.toggle('hidden', note.isTrashed || progress.completed === 0);
  }

  els.editorChecklistActive.innerHTML = '';
  for (const item of active) {
    els.editorChecklistActive.appendChild(createEditorCheckRow(note, item));
  }

  els.editorChecklistCompletedWrap.classList.toggle('hidden', completed.length === 0);
  els.editorChecklistCompletedToggle.textContent =
    `${state.editorCompletedExpanded ? '▾' : '▸'} ${t('completedCount', completed.length)}`;
  els.editorChecklistCompletedList.classList.toggle('hidden', !state.editorCompletedExpanded);
  els.editorChecklistCompletedList.innerHTML = '';
  for (const item of completed) {
    els.editorChecklistCompletedList.appendChild(createEditorCheckRow(note, item));
  }
}

function createEditorCheckRow(note, item) {
  const row = document.createElement('div');
  row.className = `editor-check-row${item.isChecked ? ' checked' : ''}`;

  const cb = document.createElement('input');
  cb.type = 'checkbox';
  cb.checked = item.isChecked;
  cb.disabled = note.isTrashed;
  cb.addEventListener('change', () => {
    const latest = state.notes.get(note.id);
    if (!latest) return;
    const now = Date.now();
    const updated = orderChecklistItems(
      latest.checklistItems.map((it) =>
        it.id === item.id ? { ...it, isChecked: !it.isChecked, updatedAtMs: now } : it,
      ),
    );
    persistNote({ ...latest, checklistItems: updated, updatedAtMs: now });
    renderEditorChecklist(state.notes.get(note.id));
  });

  const inp = document.createElement('input');
  inp.type = 'text';
  inp.className = 'editor-check-input';
  inp.dir = 'auto';
  inp.value = item.text;
  inp.readOnly = note.isTrashed;
  inp.addEventListener('change', () => {
    const latest = state.notes.get(note.id);
    if (!latest) return;
    const now = Date.now();
    const updated = latest.checklistItems.map((it) =>
      it.id === item.id ? { ...it, text: inp.value, updatedAtMs: now } : it,
    );
    persistNote({ ...latest, checklistItems: updated, updatedAtMs: now });
  });

  row.append(cb, inp);

  if (!note.isTrashed) {
    const rm = document.createElement('button');
    rm.type = 'button';
    rm.className = 'icon-btn-xs';
    rm.textContent = '×';
    rm.addEventListener('click', () => {
      const latest = state.notes.get(note.id);
      if (!latest) return;
      const updated = orderChecklistItems(latest.checklistItems.filter((it) => it.id !== item.id));
      persistNote({ ...latest, checklistItems: updated, updatedAtMs: Date.now() });
      renderEditorChecklist(state.notes.get(note.id));
    });
    row.appendChild(rm);
  }
  return row;
}

function renderEditorLabels(note) {
  els.editorLabelsRow.innerHTML = '';
  for (const label of getActiveLabels()) {
    const selected = note.labelIds.includes(label.id);
    const chip = document.createElement('button');
    chip.type = 'button';
    chip.className = `chip-btn${selected ? ' active' : ''}`;
    chip.dir = 'auto';
    chip.textContent = selected ? `✓ ${label.name}` : label.name;
    chip.disabled = note.isTrashed;
    chip.addEventListener('click', () => {
      const latest = state.notes.get(note.id);
      if (!latest) return;
      const nextIds = selected
        ? latest.labelIds.filter((id) => id !== label.id)
        : [...latest.labelIds, label.id];
      persistNote({ ...latest, labelIds: nextIds, updatedAtMs: Date.now() });
      renderEditorLabels(state.notes.get(note.id));
    });
    els.editorLabelsRow.appendChild(chip);
  }
}

function scheduleEditorSave() {
  if (!state.editingNoteId) return;
  if (state.editorSaveTimer) clearTimeout(state.editorSaveTimer);
  state.editorSaveTimer = setTimeout(() => {
    state.editorSaveTimer = null;
    flushEditorChanges();
  }, 420);
}

function flushEditorChanges() {
  if (!state.editingNoteId) return;
  const note = state.notes.get(state.editingNoteId);
  if (!note || note.isTrashed || note.deleted) return;
  const nextTitle = els.editorTitle.value;
  const nextBody = els.editorBody.value;
  if (nextTitle !== note.title || (note.type === 'TEXT' && nextBody !== note.body)) {
    const now = Date.now();
    persistNote({
      ...note,
      title: nextTitle,
      body: note.type === 'TEXT' ? nextBody : note.body,
      updatedAtMs: now,
    });
    els.editorMetaStamp.textContent = `${t('editedPrefix')} ${formatShortDateTime(now)}`;
  }
}

function toLocalDateTimeInputValue(ms) {
  const d = new Date(ms);
  const pad = (n) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

// ============================================================================
// Sticky Note Focus / Pop-Out Mode (Document PiP + In-Page Floating Sticky)
// ============================================================================

async function openStickyFocus(noteId, preferWindowPopout = false) {
  const note = state.notes.get(noteId);
  if (!note || note.deleted || note.isTrashed) return;

  if (preferWindowPopout && window.documentPictureInPicture?.requestWindow) {
    try {
      await openDocumentPipSticky(noteId);
      closeStickyFocus();
      return;
    } catch (err) {
      console.warn('[SahlNotes] Document PiP unavailable, falling back to sticky focus:', err);
    }
  }

  state.stickyNoteId = noteId;
  els.stickyFocusOverlay.classList.remove('hidden');
  populateStickyFocus(note);
}

function closeStickyFocus() {
  state.stickyNoteId = null;
  els.stickyFocusOverlay.classList.add('hidden');
}

function populateStickyFocus(note) {
  els.stickyFocusCard.dataset.color = note.colorKey || 'default';
  els.stickyFocusTitle.value = note.title || '';
  els.stickyFocusPinBtn.setAttribute('aria-pressed', note.isPinned ? 'true' : 'false');

  const isList = note.type === 'CHECKLIST';
  els.stickyFocusBody.classList.toggle('hidden', isList);
  els.stickyFocusListWrap.classList.toggle('hidden', !isList);
  if (!isList) {
    els.stickyFocusBody.value = note.body || '';
  } else {
    els.stickyFocusList.innerHTML = '';
    for (const item of orderChecklistItems(note.checklistItems)) {
      els.stickyFocusList.appendChild(createEditorCheckRow(note, item));
    }
  }
}

async function openDocumentPipSticky(noteId) {
  const note = state.notes.get(noteId);
  if (!note) return;
  if (state.stickyPipWindow && !state.stickyPipWindow.closed) {
    state.stickyPipWindow.close();
  }
  const pipWin = await window.documentPictureInPicture.requestWindow({
    width: 360,
    height: 440,
  });
  state.stickyPipWindow = pipWin;
  pipWin.document.documentElement.lang = state.lang;
  pipWin.document.documentElement.dir = state.lang === 'ar' ? 'rtl' : 'ltr';
  pipWin.document.title = note.title || t('appName');

  const style = pipWin.document.createElement('style');
  style.textContent = `
    * { box-sizing: border-box; }
    body {
      margin: 0; padding: 14px; height: 100vh; display: flex; flex-direction: column; gap: 10px;
      background: #091E18; color: #F3F8F5;
      font-family: ${state.lang === 'ar' ? "'Cairo', system-ui, sans-serif" : "'Plus Jakarta Sans', system-ui, sans-serif"};
      border-top: 3px solid #E5BC54;
    }
    .hdr { display: flex; align-items: center; justify-content: space-between; font-size: 12px; font-weight: 800; color: #E5BC54; letter-spacing: .05em; }
    input.t { background: transparent; border: none; outline: none; color: #FFF8E7; font-size: 17px; font-weight: 800; width: 100%; }
    textarea.b { flex: 1; background: #0E2A22; border: 1px solid #1E4D3E; border-radius: 12px; padding: 10px; color: #F3F8F5; font-size: 14px; line-height: 1.55; resize: none; outline: none; }
    textarea.b:focus { border-color: #E5BC54; }
    .list { flex: 1; overflow-y: auto; display: flex; flex-direction: column; gap: 6px; }
    .row { display: flex; align-items: center; gap: 8px; padding: 6px 8px; border-radius: 9px; background: #0E2A22; }
    .row input[type=checkbox] { accent-color: #1FD199; }
    .row.done span { text-decoration: line-through; opacity: .55; }
  `;
  pipWin.document.head.appendChild(style);

  const hdr = pipWin.document.createElement('div');
  hdr.className = 'hdr';
  hdr.textContent = `${t('appName')} · ${t('stickyFocusBadge')}`;

  const titleInp = pipWin.document.createElement('input');
  titleInp.className = 't';
  titleInp.dir = 'auto';
  titleInp.value = note.title || '';
  titleInp.placeholder = t('untitled');

  let pipTimer = null;
  const savePip = () => {
    const latest = state.notes.get(noteId);
    if (!latest) return;
    persistNote({
      ...latest,
      title: titleInp.value,
      body: latest.type === 'TEXT' ? bodyEl.value : latest.body,
      updatedAtMs: Date.now(),
    });
  };
  const queueSave = () => {
    if (pipTimer) clearTimeout(pipTimer);
    pipTimer = setTimeout(savePip, 350);
  };
  titleInp.addEventListener('input', queueSave);

  pipWin.document.body.append(hdr, titleInp);

  let bodyEl = null;
  if (note.type === 'CHECKLIST') {
    const list = pipWin.document.createElement('div');
    list.className = 'list';
    const drawList = () => {
      const latest = state.notes.get(noteId);
      if (!latest) return;
      list.innerHTML = '';
      for (const item of orderChecklistItems(latest.checklistItems)) {
        const row = pipWin.document.createElement('label');
        row.className = `row${item.isChecked ? ' done' : ''}`;
        const cb = pipWin.document.createElement('input');
        cb.type = 'checkbox';
        cb.checked = item.isChecked;
        cb.addEventListener('change', async () => {
          await toggleCardChecklistItem(noteId, item.id);
          drawList();
        });
        const sp = pipWin.document.createElement('span');
        sp.dir = 'auto';
        sp.textContent = item.text;
        row.append(cb, sp);
        list.appendChild(row);
      }
    };
    drawList();
    pipWin.document.body.appendChild(list);
  } else {
    bodyEl = pipWin.document.createElement('textarea');
    bodyEl.className = 'b';
    bodyEl.dir = 'auto';
    bodyEl.value = note.body || '';
    bodyEl.addEventListener('input', queueSave);
    pipWin.document.body.appendChild(bodyEl);
  }
}

// ============================================================================
// Labels Manager Modal
// ============================================================================

function openLabelsModal() {
  els.labelsModal.classList.remove('hidden');
  renderLabelsManager();
}

function closeLabelsModal() {
  els.labelsModal.classList.add('hidden');
}

function renderLabelsManager() {
  const labels = getActiveLabels();
  els.labelsModalList.innerHTML = '';
  if (labels.length === 0) {
    const empty = document.createElement('div');
    empty.style.color = 'var(--text-subtle)';
    empty.style.fontSize = '0.86rem';
    empty.textContent = t('noLabelsYet');
    els.labelsModalList.appendChild(empty);
    return;
  }
  for (const label of labels) {
    const row = document.createElement('div');
    row.className = 'label-manage-row';

    const inp = document.createElement('input');
    inp.type = 'text';
    inp.dir = 'auto';
    inp.value = label.name;
    inp.addEventListener('change', async () => {
      const next = inp.value.trim();
      if (!next || next === label.name) {
        inp.value = label.name;
        return;
      }
      await persistLabel({ ...label, name: next, updatedAtMs: Date.now() });
      renderLabelsManager();
    });

    const del = document.createElement('button');
    del.type = 'button';
    del.className = 'chip-btn danger-chip';
    del.textContent = '×';
    del.addEventListener('click', async () => {
      if (!confirm(t('confirmDeleteLabel'))) return;
      const now = Date.now();
      await persistLabel({ ...label, deleted: true, updatedAtMs: now });
      for (const n of state.notes.values()) {
        if (!n.deleted && n.labelIds.includes(label.id)) {
          await persistNote({
            ...n,
            labelIds: n.labelIds.filter((id) => id !== label.id),
            updatedAtMs: now,
          });
        }
      }
      renderLabelsManager();
    });

    row.append(inp, del);
    els.labelsModalList.appendChild(row);
  }
}

async function createLabelByName(rawName, attachNoteId = null) {
  const name = String(rawName || '').trim();
  if (!name) return null;
  const existing = getActiveLabels().find((l) => l.name.toLowerCase() === name.toLowerCase());
  const label = existing || {
    id: newId(),
    name,
    updatedAtMs: Date.now(),
    deleted: false,
  };
  if (!existing) await persistLabel(label);
  if (attachNoteId) {
    const note = state.notes.get(attachNoteId);
    if (note && !note.labelIds.includes(label.id)) {
      await persistNote({
        ...note,
        labelIds: [...note.labelIds, label.id],
        updatedAtMs: Date.now(),
      });
    }
  }
  return label;
}

// ============================================================================
// Desktop Reminder Notifications
// ============================================================================

function computeNextReminderMs(scheduledMs, repeat, nowMs) {
  if (!repeat || repeat === 'NONE') return null;
  const d = new Date(scheduledMs);
  let guard = 0;
  while (d.getTime() <= nowMs && guard < 1000) {
    if (repeat === 'DAILY') d.setDate(d.getDate() + 1);
    else if (repeat === 'WEEKLY') d.setDate(d.getDate() + 7);
    else if (repeat === 'MONTHLY') d.setMonth(d.getMonth() + 1);
    else return null;
    guard++;
  }
  return d.getTime();
}

async function checkDueReminders() {
  if (typeof Notification === 'undefined' || Notification.permission !== 'granted') return;
  const now = Date.now();
  for (const note of state.notes.values()) {
    if (note.deleted || note.isTrashed || note.isArchived || !note.reminderAtMs) continue;
    if (note.reminderAtMs <= now) {
      const title = note.title || t('untitled');
      const body = note.isLocked
        ? t('lockedPreview')
        : note.type === 'CHECKLIST'
          ? note.checklistItems
              .slice(0, 3)
              .map((i) => `${i.isChecked ? '[x]' : '[ ]'} ${i.text}`)
              .join('\n')
          : (note.body || '').slice(0, 160);

      fireDesktopNotification(title, body, note.id);

      const nextMs = computeNextReminderMs(note.reminderAtMs, note.reminderRepeat, now);
      await persistNote({
        ...note,
        reminderAtMs: nextMs,
        reminderRepeat: nextMs ? note.reminderRepeat : 'NONE',
        updatedAtMs: now,
      });
    }
  }
}

async function fireDesktopNotification(title, body, noteId) {
  const options = {
    body,
    icon: './icons/icon-192.png',
    badge: './icons/icon-192.png',
    tag: `sahlnotes-reminder-${noteId}`,
    data: { noteId },
  };
  try {
    const reg = await navigator.serviceWorker?.getRegistration();
    if (reg && reg.showNotification) {
      await reg.showNotification(title, options);
      return;
    }
  } catch {
    // fallback below
  }
  try {
    const n = new Notification(title, options);
    n.onclick = () => {
      window.focus();
      openNoteEditor(noteId);
    };
  } catch {
    // ignore
  }
}

function startReminderLoop() {
  if (state.reminderTimer) clearInterval(state.reminderTimer);
  state.reminderTimer = setInterval(checkDueReminders, 15_000);
  checkDueReminders();
}

// ============================================================================
// Auth Flow & App Shell Transitions
// ============================================================================

function showScreen(mode) {
  els.bootScreen.classList.toggle('hidden', mode !== 'boot');
  els.authScreen.classList.toggle('hidden', mode !== 'auth');
  els.appShell.classList.toggle('hidden', mode !== 'app');
}

async function handleGoogleSignIn() {
  els.authError.classList.add('hidden');
  els.googleSignInBtn.disabled = true;
  try {
    await signInWithPopup(auth, googleProvider);
  } catch (err) {
    const code = err?.code || '';
    if (REDIRECT_FALLBACK_CODES.has(code)) {
      try {
        sessionStorage.setItem(REDIRECT_FLAG, '1');
      } catch {
        // ignore
      }
      await signInWithRedirect(auth, googleProvider);
      return;
    }
    if (code !== 'auth/popup-closed-by-user') {
      els.authError.textContent = err?.message || 'Google Sign-In failed.';
      els.authError.classList.remove('hidden');
    }
  } finally {
    els.googleSignInBtn.disabled = false;
  }
}

async function consumeAuthRedirectIfPending() {
  let pending = false;
  try {
    pending = sessionStorage.getItem(REDIRECT_FLAG) === '1';
    if (pending) sessionStorage.removeItem(REDIRECT_FLAG);
  } catch {
    pending = false;
  }
  if (!pending) return;
  try {
    await getRedirectResult(auth);
  } catch (err) {
    console.warn('[SahlNotes] Redirect sign-in error:', err);
  }
}

function closeMobileSidebar() {
  els.sidebar.classList.remove('open');
  els.sidebarBackdrop.classList.add('hidden');
}

// ============================================================================
// Event Bindings & Boot
// ============================================================================

function bindEvents() {
  const toggleLang = () => {
    state.lang = state.lang === 'ar' ? 'en' : 'ar';
    savePrefs();
    applyLanguage();
  };
  els.authLangBtn.addEventListener('click', toggleLang);
  els.langToggleBtn.addEventListener('click', toggleLang);

  els.googleSignInBtn.addEventListener('click', handleGoogleSignIn);
  els.offlineContinueBtn.addEventListener('click', () => {
    state.guestMode = true;
    savePrefs();
    setSyncState('local');
    renderUserCard();
    showScreen('app');
    renderAll();
    startReminderLoop();
  });

  els.authActionBtn.addEventListener('click', async () => {
    if (state.user) {
      detachFirestoreListeners();
      await fbSignOut(auth);
      state.user = null;
      state.guestMode = false;
      savePrefs();
      showScreen('auth');
    } else {
      await handleGoogleSignIn();
    }
  });

  // Mobile sidebar
  els.openSidebarBtn.addEventListener('click', () => {
    els.sidebar.classList.add('open');
    els.sidebarBackdrop.classList.remove('hidden');
  });
  els.closeSidebarBtn.addEventListener('click', closeMobileSidebar);
  els.sidebarBackdrop.addEventListener('click', closeMobileSidebar);

  // Static nav buttons
  document.querySelectorAll('.nav-item[data-nav]').forEach((btn) => {
    btn.addEventListener('click', () => {
      state.nav = btn.dataset.nav;
      closeMobileSidebar();
      renderAll();
    });
  });

  els.manageLabelsBtn.addEventListener('click', () => {
    closeMobileSidebar();
    openLabelsModal();
  });

  // Search
  els.searchInput.addEventListener('input', () => {
    state.searchQuery = els.searchInput.value;
    els.clearSearchBtn.classList.toggle('hidden', !state.searchQuery);
    renderNotesView();
  });
  els.clearSearchBtn.addEventListener('click', () => {
    state.searchQuery = '';
    els.searchInput.value = '';
    els.clearSearchBtn.classList.add('hidden');
    renderNotesView();
  });

  // Layout toggle (2-col masonry vs list)
  els.layoutToggleBtn.addEventListener('click', () => {
    state.layout = state.layout === 'grid' ? 'list' : 'grid';
    savePrefs();
    updateLayoutButton();
  });

  // Desktop notifications toggle
  els.notifToggleBtn.addEventListener('click', async () => {
    if (typeof Notification === 'undefined') return;
    if (Notification.permission === 'denied') {
      showToast(t('alertsBlockedToast'));
      return;
    }
    if (Notification.permission !== 'granted') {
      const res = await Notification.requestPermission();
      updateNotificationButton();
      if (res === 'granted') {
        showToast(t('alertsEnabledToast'));
        checkDueReminders();
      } else {
        showToast(t('alertsBlockedToast'));
      }
    } else {
      showToast(t('alertsEnabledToast'));
      checkDueReminders();
    }
  });

  els.emptyTrashBtn.addEventListener('click', emptyTrash);

  // Sticky Quick-Capture controls
  els.qcForm.addEventListener('submit', handleQuickCaptureSubmit);
  els.qcTypeNoteBtn.addEventListener('click', () => {
    state.qcType = 'TEXT';
    renderQuickCaptureMeta();
    els.qcBody.focus();
  });
  els.qcTypeListBtn.addEventListener('click', () => {
    state.qcType = 'CHECKLIST';
    renderQuickCaptureMeta();
    els.qcNewItemInput.focus();
  });
  els.qcPinBtn.addEventListener('click', () => {
    state.qcPinned = !state.qcPinned;
    renderQuickCaptureMeta();
  });
  els.qcBody.addEventListener('keydown', (e) => {
    if ((e.ctrlKey || e.metaKey) && e.key === 'Enter') {
      e.preventDefault();
      els.qcForm.requestSubmit();
    }
  });
  const pushDraftChecklistItem = () => {
    const val = els.qcNewItemInput.value.trim();
    if (!val) return;
    state.qcDraftItems.push(val);
    els.qcNewItemInput.value = '';
    renderQuickCaptureMeta();
    els.qcNewItemInput.focus();
  };
  els.qcAddItemBtn.addEventListener('click', pushDraftChecklistItem);
  els.qcNewItemInput.addEventListener('keydown', (e) => {
    if (e.key === 'Enter') {
      e.preventDefault();
      pushDraftChecklistItem();
    }
  });
  els.qcClearBtn.addEventListener('click', resetQuickCapture);

  // Editor modal bindings
  els.editorBackdrop.addEventListener('click', closeNoteEditor);
  els.editorCloseBtn.addEventListener('click', closeNoteEditor);
  els.editorTitle.addEventListener('input', scheduleEditorSave);
  els.editorBody.addEventListener('input', scheduleEditorSave);

  els.editorPreviewBtn.addEventListener('click', () => {
    if (!state.editingNoteId) return;
    flushEditorChanges();
    state.editorPreview = !state.editorPreview;
    populateEditor(state.notes.get(state.editingNoteId));
  });

  els.editorMarkdownPreview.addEventListener('click', (e) => {
    const tagBtn = e.target.closest('.md-tag');
    if (tagBtn) {
      const tag = tagBtn.dataset.tag;
      if (tag) {
        closeNoteEditor();
        state.nav = 'notes';
        state.smartFilter = `tag:${tag}`;
        renderAll();
      }
      return;
    }
    const wikiBtn = e.target.closest('.md-wiki');
    if (wikiBtn) {
      const targetTitle = normalizeArabicSearch(wikiBtn.dataset.wiki || '');
      if (!targetTitle) return;
      const match = Array.from(state.notes.values()).find(
        (n) =>
          !n.deleted &&
          !n.isTrashed &&
          n.id !== state.editingNoteId &&
          normalizeArabicSearch(n.title || '') === targetTitle,
      );
      if (match) {
        openNoteEditor(match.id);
      } else {
        showToast(t('wikiNotFound'));
      }
    }
  });

  els.editorUncheckAllBtn.addEventListener('click', async () => {
    if (!state.editingNoteId) return;
    const note = state.notes.get(state.editingNoteId);
    if (!note || note.isTrashed) return;
    const now = Date.now();
    const resetItems = orderChecklistItems(
      note.checklistItems.map((it) => (it.isChecked ? { ...it, isChecked: false, updatedAtMs: now } : it)),
    );
    await persistNote({ ...note, checklistItems: resetItems, updatedAtMs: now });
    renderEditorChecklist(state.notes.get(note.id));
  });

  els.editorPinBtn.addEventListener('click', async () => {
    if (!state.editingNoteId) return;
    await togglePinNote(state.editingNoteId);
    populateEditor(state.notes.get(state.editingNoteId));
  });

  els.editorPopoutBtn.addEventListener('click', () => {
    if (!state.editingNoteId) return;
    const id = state.editingNoteId;
    closeNoteEditor();
    openStickyFocus(id, true);
  });

  const addEditorChecklistItem = async () => {
    if (!state.editingNoteId) return;
    const text = els.editorChecklistAddInput.value.trim();
    if (!text) return;
    const note = state.notes.get(state.editingNoteId);
    if (!note || note.isTrashed) return;
    const now = Date.now();
    const nextItems = orderChecklistItems([
      ...note.checklistItems,
      { id: newId(), text, isChecked: false, position: note.checklistItems.length, updatedAtMs: now },
    ]);
    els.editorChecklistAddInput.value = '';
    await persistNote({ ...note, checklistItems: nextItems, updatedAtMs: now });
    renderEditorChecklist(state.notes.get(note.id));
    els.editorChecklistAddInput.focus();
  };
  els.editorChecklistAddBtn.addEventListener('click', addEditorChecklistItem);
  els.editorChecklistAddInput.addEventListener('keydown', (e) => {
    if (e.key === 'Enter') {
      e.preventDefault();
      addEditorChecklistItem();
    }
  });
  els.editorChecklistCompletedToggle.addEventListener('click', () => {
    state.editorCompletedExpanded = !state.editorCompletedExpanded;
    if (state.editingNoteId) renderEditorChecklist(state.notes.get(state.editingNoteId));
  });

  els.editorConvertBtn.addEventListener('click', async () => {
    if (!state.editingNoteId) return;
    flushEditorChanges();
    const note = state.notes.get(state.editingNoteId);
    if (!note || note.isTrashed) return;
    const now = Date.now();
    if (note.type === 'TEXT') {
      const items = (note.body || '')
        .split(/\r?\n/)
        .map((l) => l.trim())
        .filter(Boolean)
        .map((text, idx) => ({ id: newId(), text, isChecked: false, position: idx, updatedAtMs: now }));
      await persistNote({ ...note, type: 'CHECKLIST', body: '', checklistItems: items, updatedAtMs: now });
    } else {
      const body = orderChecklistItems(note.checklistItems)
        .map((i) => i.text)
        .filter(Boolean)
        .join('\n');
      await persistNote({ ...note, type: 'TEXT', body, checklistItems: [], updatedAtMs: now });
    }
    populateEditor(state.notes.get(note.id));
  });

  const updateReminderFromInputs = async () => {
    if (!state.editingNoteId) return;
    const note = state.notes.get(state.editingNoteId);
    if (!note || note.isTrashed) return;
    const raw = els.editorReminderInput.value;
    const ms = raw ? new Date(raw).getTime() : null;
    const repeat = ms ? els.editorReminderRepeat.value : 'NONE';
    await persistNote({
      ...note,
      reminderAtMs: Number.isFinite(ms) ? ms : null,
      reminderRepeat: repeat,
      updatedAtMs: Date.now(),
    });
    els.editorReminderClearBtn.classList.toggle('hidden', !ms);
  };
  els.editorReminderInput.addEventListener('change', updateReminderFromInputs);
  els.editorReminderRepeat.addEventListener('change', updateReminderFromInputs);
  els.editorReminderClearBtn.addEventListener('click', async () => {
    els.editorReminderInput.value = '';
    els.editorReminderRepeat.value = 'NONE';
    await updateReminderFromInputs();
  });

  els.editorAddLabelBtn.addEventListener('click', async () => {
    if (!state.editingNoteId) return;
    const name = els.editorNewLabelInput.value.trim();
    if (!name) return;
    els.editorNewLabelInput.value = '';
    await createLabelByName(name, state.editingNoteId);
    renderEditorLabels(state.notes.get(state.editingNoteId));
  });
  els.editorNewLabelInput.addEventListener('keydown', (e) => {
    if (e.key === 'Enter') {
      e.preventDefault();
      els.editorAddLabelBtn.click();
    }
  });

  els.editorCopyBtn.addEventListener('click', async () => {
    if (!state.editingNoteId) return;
    flushEditorChanges();
    const note = state.notes.get(state.editingNoteId);
    if (!note) return;
    const bodyText =
      note.type === 'CHECKLIST'
        ? orderChecklistItems(note.checklistItems)
            .map((i) => `${i.isChecked ? '[x]' : '[ ]'} ${i.text}`)
            .join('\n')
        : note.body;
    const full = [note.title, bodyText].filter(Boolean).join('\n\n');
    try {
      await navigator.clipboard.writeText(full);
      showToast(t('copiedToast'));
    } catch {
      // ignore
    }
  });

  els.editorArchiveBtn.addEventListener('click', async () => {
    if (!state.editingNoteId) return;
    const id = state.editingNoteId;
    closeNoteEditor();
    await toggleArchiveNote(id);
  });
  els.editorTrashBtn.addEventListener('click', () => {
    if (state.editingNoteId) moveNoteToTrash(state.editingNoteId);
  });
  els.editorRestoreBtn.addEventListener('click', async () => {
    if (!state.editingNoteId) return;
    await restoreNote(state.editingNoteId);
    populateEditor(state.notes.get(state.editingNoteId));
  });
  els.editorDeleteForeverBtn.addEventListener('click', () => {
    if (state.editingNoteId) deleteNoteForever(state.editingNoteId);
  });

  // Sticky Focus overlay bindings
  let stickySaveTimer = null;
  const queueStickySave = () => {
    if (!state.stickyNoteId) return;
    if (stickySaveTimer) clearTimeout(stickySaveTimer);
    stickySaveTimer = setTimeout(() => {
      const note = state.notes.get(state.stickyNoteId);
      if (!note || note.isTrashed) return;
      persistNote({
        ...note,
        title: els.stickyFocusTitle.value,
        body: note.type === 'TEXT' ? els.stickyFocusBody.value : note.body,
        updatedAtMs: Date.now(),
      });
    }, 350);
  };
  els.stickyFocusTitle.addEventListener('input', queueStickySave);
  els.stickyFocusBody.addEventListener('input', queueStickySave);
  els.stickyFocusAddInput.addEventListener('keydown', async (e) => {
    if (e.key !== 'Enter' || !state.stickyNoteId) return;
    e.preventDefault();
    const text = els.stickyFocusAddInput.value.trim();
    if (!text) return;
    const note = state.notes.get(state.stickyNoteId);
    if (!note) return;
    const now = Date.now();
    const nextItems = orderChecklistItems([
      ...note.checklistItems,
      { id: newId(), text, isChecked: false, position: note.checklistItems.length, updatedAtMs: now },
    ]);
    els.stickyFocusAddInput.value = '';
    await persistNote({ ...note, checklistItems: nextItems, updatedAtMs: now });
    populateStickyFocus(state.notes.get(note.id));
  });
  els.stickyFocusPinBtn.addEventListener('click', async () => {
    if (!state.stickyNoteId) return;
    await togglePinNote(state.stickyNoteId);
    populateStickyFocus(state.notes.get(state.stickyNoteId));
  });
  els.stickyFocusPopWindowBtn.addEventListener('click', () => {
    if (state.stickyNoteId) openStickyFocus(state.stickyNoteId, true);
  });
  els.stickyFocusCloseBtn.addEventListener('click', closeStickyFocus);

  // Labels Manager Modal
  els.labelsBackdrop.addEventListener('click', closeLabelsModal);
  els.closeLabelsModalBtn.addEventListener('click', closeLabelsModal);
  els.createLabelModalBtn.addEventListener('click', async () => {
    const name = els.newLabelModalInput.value.trim();
    if (!name) return;
    els.newLabelModalInput.value = '';
    await createLabelByName(name);
    renderLabelsManager();
  });
  els.newLabelModalInput.addEventListener('keydown', (e) => {
    if (e.key === 'Enter') {
      e.preventDefault();
      els.createLabelModalBtn.click();
    }
  });

  // Escape closes modals
  window.addEventListener('keydown', (e) => {
    if (e.key === 'Escape') {
      if (!els.editorModal.classList.contains('hidden')) closeNoteEditor();
      else if (!els.labelsModal.classList.contains('hidden')) closeLabelsModal();
      else if (!els.stickyFocusOverlay.classList.contains('hidden')) closeStickyFocus();
    }
  });

  // Connectivity & visibility
  window.addEventListener('online', () => {
    if (state.user) setSyncState('synced');
  });
  window.addEventListener('offline', () => {
    if (state.user) setSyncState('offline');
  });
  document.addEventListener('visibilitychange', () => {
    if (document.visibilityState === 'visible') checkDueReminders();
  });

  // PWA install prompt
  window.addEventListener('beforeinstallprompt', (e) => {
    e.preventDefault();
    state.deferredInstallPrompt = e;
    els.installPwaBtn.classList.remove('hidden');
  });
  els.installPwaBtn.addEventListener('click', async () => {
    if (!state.deferredInstallPrompt) return;
    state.deferredInstallPrompt.prompt();
    await state.deferredInstallPrompt.userChoice;
    state.deferredInstallPrompt = null;
    els.installPwaBtn.classList.add('hidden');
  });

  // Service worker notification click bridge
  if (navigator.serviceWorker) {
    navigator.serviceWorker.addEventListener('message', (event) => {
      if (event.data?.type === 'SAHLNOTES_OPEN_NOTE' && event.data.noteId) {
        openNoteEditor(event.data.noteId);
      }
    });
  }
}

async function init() {
  loadLocalCache();
  bindEvents();
  initPowerFeaturesV050();
  applyLanguage();

  // Register Service Worker
  if ('serviceWorker' in navigator) {
    navigator.serviceWorker.register('./sw.js').catch((err) => {
      console.warn('[SahlNotes] SW registration skipped:', err);
    });
  }

  // Handle shortcut URL hash
  if (window.location.hash === '#pinned') state.nav = 'pinned';

  await consumeAuthRedirectIfPending();

  onAuthStateChanged(auth, (user) => {
    state.user = user;
    if (user) {
      state.guestMode = false;
      savePrefs();
      renderUserCard();
      showScreen('app');
      attachFirestoreListeners(user.uid);
      startReminderLoop();
    } else if (state.guestMode) {
      detachFirestoreListeners();
      setSyncState('local');
      renderUserCard();
      showScreen('app');
      purgeExpiredTrash();
      renderAll();
      startReminderLoop();
    } else {
      detachFirestoreListeners();
      showScreen('auth');
    }
  });
}

init();

// ============================================================================
// v0.5.0 Web PWA Parity: Light/Dark Theme, Cmd+K Palette, Markdown Toolbar,
// Backlinks, Word Stats, and Built-in + Custom User Templates
// ============================================================================

const THEME_STORAGE_KEY = 'sahlnotes_theme_v1';
const CUSTOM_TEMPLATES_KEY = 'sahlnotes_custom_templates_v1';

function getSavedThemeMode() {
  try {
    return localStorage.getItem(THEME_STORAGE_KEY) || 'system';
  } catch {
    return 'system';
  }
}

function applyPwaTheme(mode) {
  const effective = mode === 'system'
    ? (window.matchMedia && window.matchMedia('(prefers-color-scheme: light)').matches ? 'light' : 'dark')
    : mode;
  document.documentElement.dataset.theme = effective;
  const meta = document.querySelector('meta[name="theme-color"]');
  if (meta) meta.setAttribute('content', effective === 'light' ? '#F4F1EA' : '#0E1513');
  const lbl = document.getElementById('themeToggleLabel');
  if (lbl) {
    const isAr = state.lang === 'ar';
    if (mode === 'light') lbl.textContent = isAr ? 'فاتح' : 'Light';
    else if (mode === 'dark') lbl.textContent = isAr ? 'داكن' : 'Dark';
    else lbl.textContent = isAr ? 'النظام' : 'System';
  }
}

function updateEditorWordStatsAndBacklinks(note) {
  const statsEl = document.getElementById('editorWordStats');
  if (statsEl) {
    const combined = [
      els.editorTitle.value || '',
      note.type === 'CHECKLIST'
        ? (note.checklistItems || []).map((i) => i.text || '').join(' ')
        : (els.editorBody.value || ''),
    ].join(' ').trim();
    const words = combined ? combined.split(/\s+/).filter(Boolean).length : 0;
    const mins = words === 0 ? 0 : Math.max(1, Math.ceil(words / 200));
    statsEl.textContent = words === 0
      ? ''
      : (state.lang === 'ar' ? `${words} كلمة · ${mins} د` : `${words} words · ${mins}m read`);
  }

  const wrap = document.getElementById('editorBacklinksWrap');
  const titleEl = document.getElementById('editorBacklinksTitle');
  const listEl = document.getElementById('editorBacklinksList');
  if (!wrap || !titleEl || !listEl) return;

  const normTitle = normalizeArabic(note.title || '');
  if (!normTitle) {
    wrap.classList.add('hidden');
    return;
  }
  const linking = [];
  for (const cand of state.notes.values()) {
    if (cand.id === note.id || cand.deleted || cand.isTrashed || cand.isLocked) continue;
    const hay = `${cand.body || ''}\n${(cand.checklistItems || []).map((i) => i.text || '').join('\n')}`;
    const matches = [...hay.matchAll(/\[\[([^\[\]\r\n]{1,120})\]\]/g)];
    if (matches.some((m) => normalizeArabic(m[1]) === normTitle)) {
      linking.push(cand);
    }
  }
  if (linking.length === 0) {
    wrap.classList.add('hidden');
    return;
  }
  wrap.classList.remove('hidden');
  titleEl.textContent = state.lang === 'ar'
    ? `مرتبط من (${linking.length})`
    : `Linked from (${linking.length})`;
  listEl.innerHTML = '';
  for (const src of linking) {
    const btn = document.createElement('button');
    btn.type = 'button';
    btn.className = 'backlink-chip';
    btn.textContent = src.title || (state.lang === 'ar' ? 'ملاحظة بدون عنوان' : 'Untitled note');
    btn.addEventListener('click', () => openNoteEditor(src.id));
    listEl.appendChild(btn);
  }
}

function loadCustomTemplates() {
  try {
    const raw = localStorage.getItem(CUSTOM_TEMPLATES_KEY);
    return raw ? JSON.parse(raw) : [];
  } catch {
    return [];
  }
}

function saveCustomTemplates(list) {
  try {
    localStorage.setItem(CUSTOM_TEMPLATES_KEY, JSON.stringify(list));
  } catch {}
}

function getBuiltInTemplates() {
  const ar = state.lang === 'ar';
  return [
    {
      id: 'builtin_meeting',
      title: ar ? 'ملاحظات اجتماع' : 'Meeting Notes',
      type: 'TEXT',
      colorKey: 'navy',
      body: ar
        ? '## جدول الأعمال\n- \n\n## أهم القرارات\n- \n\n## المهام المطلوبة\n- [ ] \n\n#اجتماع'
        : '## Agenda\n- \n\n## Key Decisions\n- \n\n## Action Items\n- [ ] \n\n#meeting',
      checklistItems: [],
    },
    {
      id: 'builtin_travel',
      title: ar ? 'قائمة تجهيز السفر' : 'Travel Packing Checklist',
      type: 'CHECKLIST',
      colorKey: 'default',
      body: '',
      checklistItems: (ar
        ? ['جواز السفر والبطاقة', 'شاحن الهاتف', 'سجادة صلاة', 'الملابس', 'الأدوية']
        : ['Passport & ID', 'Phone charger & power bank', 'Prayer mat', 'Clothes', 'Medications']
      ).map((text, idx) => ({ id: newId(), text, isChecked: false, position: idx, updatedAtMs: Date.now() })),
    },
    {
      id: 'builtin_adhkar',
      title: ar ? 'الأذكار والامتنان اليومي' : 'Daily Gratitude & Adhkar',
      type: 'CHECKLIST',
      colorKey: 'gold',
      body: '',
      checklistItems: (ar
        ? ['أذكار الصباح', 'الورد اليومي من القرآن', 'الحمد لله على ٣ نعم اليوم', 'أذكار المساء', 'أذكار النوم']
        : ['Morning Adhkar', 'Daily Quran portion', 'Gratitude — 3 blessings today', 'Evening Adhkar', 'Before-sleep Adhkar']
      ).map((text, idx) => ({ id: newId(), text, isChecked: false, position: idx, updatedAtMs: Date.now() })),
    },
    {
      id: 'builtin_worklog',
      title: ar ? 'سجل المعدات والعمل' : 'Equipment / Work Log',
      type: 'TEXT',
      colorKey: 'olive',
      body: ar
        ? '**الجهاز / المعدة:** \n**الموقع:** \n\n## الملاحظات\n- \n\n#عمل'
        : '**Unit / Equipment:** \n**Location:** \n\n## Findings\n- \n\n#worklog',
      checklistItems: [],
    },
  ];
}

function initPowerFeaturesV050() {
  // 1) Theme toggle (System -> Light -> Dark)
  let themeMode = getSavedThemeMode();
  applyPwaTheme(themeMode);
  const themeBtn = document.getElementById('themeToggleBtn');
  themeBtn?.addEventListener('click', () => {
    const order = ['system', 'light', 'dark'];
    themeMode = order[(order.indexOf(themeMode) + 1) % order.length];
    try { localStorage.setItem(THEME_STORAGE_KEY, themeMode); } catch {}
    applyPwaTheme(themeMode);
  });
  window.matchMedia?.('(prefers-color-scheme: light)')?.addEventListener('change', () => {
    if (themeMode === 'system') applyPwaTheme('system');
  });

  // 2) Editor Markdown Formatting Toolbar
  const fmtBar = document.getElementById('editorFmtBar');
  fmtBar?.addEventListener('click', (e) => {
    const btn = e.target.closest('[data-fmt]');
    if (!btn || !els.editorBody || els.editorBody.readOnly) return;
    const action = btn.dataset.fmt;
    const ta = els.editorBody;
    const start = ta.selectionStart ?? ta.value.length;
    const end = ta.selectionEnd ?? ta.value.length;
    const val = ta.value;
    const sel = val.slice(start, end);
    let next = val;
    let ns = start;
    let ne = end;

    const wrap = (pre, suf) => {
      next = val.slice(0, start) + pre + sel + suf + val.slice(end);
      ns = start + pre.length;
      ne = ns + sel.length;
    };
    const prefixLine = (pre) => {
      const lineStart = val.lastIndexOf('\n', Math.max(0, start - 1)) + 1;
      const before = val.slice(0, lineStart);
      const rest = val.slice(lineStart);
      next = before + pre + rest;
      ns = start + pre.length;
      ne = end + pre.length;
    };

    if (action === 'bold') wrap('**', '**');
    else if (action === 'italic') wrap('*', '*');
    else if (action === 'code') wrap('`', '`');
    else if (action === 'wikilink') wrap('[[', ']]');
    else if (action === 'heading') prefixLine('## ');
    else if (action === 'bullet') prefixLine('- ');
    else if (action === 'checklist') prefixLine('- [ ] ');
    else if (action === 'quote') prefixLine('> ');

    ta.value = next;
    ta.focus();
    ta.setSelectionRange(ns, ne);
    ta.dispatchEvent(new Event('input', { bubbles: true }));
  });

  els.editorBody?.addEventListener('input', () => {
    const note = state.editingNoteId ? state.notes.get(state.editingNoteId) : null;
    if (note) updateEditorWordStatsAndBacklinks(note);
  });

  // 3) Templates Modal + Save as Template
  const templatesModal = document.getElementById('templatesModal');
  const templatesList = document.getElementById('templatesModalList');
  const openTemplatesModal = () => {
    if (!templatesModal || !templatesList) return;
    templatesList.innerHTML = '';
    const custom = loadCustomTemplates();
    const builtIn = getBuiltInTemplates();

    const addSection = (label, items, deletable) => {
      if (!items.length) return;
      const h = document.createElement('div');
      h.className = 'meta-block-label';
      h.textContent = label;
      templatesList.appendChild(h);
      for (const tpl of items) {
        const row = document.createElement('div');
        row.className = 'template-row';
        const btn = document.createElement('button');
        btn.type = 'button';
        btn.style.cssText = 'flex:1;text-align:start;background:none;border:none;padding:0;';
        btn.innerHTML = `<strong>${escapeHtml(tpl.title)}</strong><div class="cmd-item-sub">${tpl.type === 'CHECKLIST' ? 'Checklist' : 'Note'}</div>`;
        btn.addEventListener('click', async () => {
          templatesModal.classList.add('hidden');
          const now = Date.now();
          const created = {
            id: newId(),
            title: tpl.title,
            body: tpl.body || '',
            type: tpl.type || 'TEXT',
            colorKey: tpl.colorKey || 'default',
            isPinned: false,
            isArchived: false,
            isTrashed: false,
            trashedAtMs: null,
            createdAtMs: now,
            updatedAtMs: now,
            deleted: false,
            reminderAtMs: null,
            reminderRepeat: 'NONE',
            isPinnedToShade: false,
            isLocked: false,
            labelIds: [],
            checklistItems: (tpl.checklistItems || []).map((i, idx) => ({
              id: newId(),
              text: i.text || '',
              isChecked: false,
              position: idx,
              updatedAtMs: now,
            })),
          };
          await persistNote(created);
          openNoteEditor(created.id);
        });
        row.appendChild(btn);
        if (deletable) {
          const del = document.createElement('button');
          del.type = 'button';
          del.className = 'chip-btn danger-chip';
          del.textContent = '×';
          del.addEventListener('click', () => {
            saveCustomTemplates(loadCustomTemplates().filter((x) => x.id !== tpl.id));
            openTemplatesModal();
          });
          row.appendChild(del);
        }
        templatesList.appendChild(row);
      }
    };

    addSection(state.lang === 'ar' ? 'قوالبي' : 'My Templates', custom, true);
    addSection(state.lang === 'ar' ? 'القوالب الجاهزة' : 'Starter Templates', builtIn, false);
    templatesModal.classList.remove('hidden');
  };

  document.getElementById('qcTemplatesBtn')?.addEventListener('click', openTemplatesModal);
  document.getElementById('templatesBackdrop')?.addEventListener('click', () => templatesModal?.classList.add('hidden'));
  document.getElementById('closeTemplatesModalBtn')?.addEventListener('click', () => templatesModal?.classList.add('hidden'));

  document.getElementById('editorSaveTemplateBtn')?.addEventListener('click', () => {
    const note = state.editingNoteId ? state.notes.get(state.editingNoteId) : null;
    if (!note || note.isLocked) return;
    const list = loadCustomTemplates();
    list.unshift({
      id: newId(),
      title: (els.editorTitle.value || '').trim() || (state.lang === 'ar' ? 'قالب مخصص' : 'Custom Template'),
      body: els.editorBody.value || '',
      type: note.type,
      colorKey: note.colorKey || 'default',
      checklistItems: (note.checklistItems || []).map((i, idx) => ({ text: i.text, position: idx })),
    });
    saveCustomTemplates(list.slice(0, 30));
    showToast(state.lang === 'ar' ? 'تم الحفظ في قوالبي' : 'Saved to My Templates');
  });

  // 4) Cmd/Ctrl+K Command Palette
  const cmdModal = document.getElementById('cmdPaletteModal');
  const cmdInput = document.getElementById('cmdPaletteInput');
  const cmdResults = document.getElementById('cmdPaletteResults');
  let activeIdx = 0;

  const renderCmdResults = () => {
    if (!cmdResults || !cmdInput) return;
    const q = normalizeArabic(cmdInput.value || '');
    const ar = state.lang === 'ar';
    const actions = [
      {
        title: ar ? 'ملاحظة جديدة' : 'New Note',
        sub: 'Action',
        run: () => {
          cmdModal.classList.add('hidden');
          els.qcTitle?.focus();
        },
      },
      {
        title: ar ? 'القوالب الجاهزة وقوالبي' : 'Open Templates',
        sub: 'Action',
        run: () => {
          cmdModal.classList.add('hidden');
          openTemplatesModal();
        },
      },
      {
        title: ar ? 'تبديل المظهر (فاتح / داكن)' : 'Toggle Light / Dark Theme',
        sub: 'Theme',
        run: () => {
          cmdModal.classList.add('hidden');
          themeBtn?.click();
        },
      },
      {
        title: ar ? 'تصدير نسخة احتياطية JSON' : 'Export JSON Backup',
        sub: 'Backup',
        run: () => {
          cmdModal.classList.add('hidden');
          const blob = new Blob(
            [JSON.stringify({ app: 'com.sahl.notes', schemaVersion: 4, exportedAtMs: Date.now(), notes: [...state.notes.values()], labels: [...state.labels.values()] }, null, 2)],
            { type: 'application/json' }
          );
          const a = document.createElement('a');
          a.href = URL.createObjectURL(blob);
          a.download = `SahlNotes-web-backup-${new Date().toISOString().slice(0, 10)}.json`;
          a.click();
          URL.revokeObjectURL(a.href);
        },
      },
    ];

    const matchingActions = actions.filter((a) => !q || normalizeArabic(a.title).includes(q));
    const matchingNotes = [...state.notes.values()]
      .filter((n) => !n.deleted && !n.isTrashed)
      .filter((n) => {
        if (!q) return true;
        const hay = normalizeArabic(`${n.title || ''} ${n.isLocked ? '' : (n.body || '')} ${n.isLocked ? '' : (n.checklistItems || []).map((i) => i.text).join(' ')}`);
        return q.split(' ').every((tok) => hay.includes(tok));
      })
      .sort((a, b) => (b.updatedAtMs || 0) - (a.updatedAtMs || 0))
      .slice(0, 12)
      .map((n) => ({
        title: n.title || (ar ? 'ملاحظة بدون عنوان' : 'Untitled note'),
        sub: n.isLocked ? '🔒' : (n.type === 'CHECKLIST' ? '☑ Checklist' : 'Note'),
        run: () => {
          cmdModal.classList.add('hidden');
          openNoteEditor(n.id);
        },
      }));

    const rows = [...matchingNotes, ...matchingActions];
    activeIdx = Math.min(activeIdx, Math.max(0, rows.length - 1));
    cmdResults.innerHTML = '';
    rows.forEach((item, idx) => {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = `cmd-item${idx === activeIdx ? ' active' : ''}`;
      btn.innerHTML = `<span>${escapeHtml(item.title)}</span><span class="cmd-item-sub">${escapeHtml(item.sub)}</span>`;
      btn.addEventListener('click', item.run);
      cmdResults.appendChild(btn);
    });
    cmdResults._rows = rows;
  };

  const openCmdPalette = () => {
    if (!cmdModal || !cmdInput) return;
    cmdInput.value = '';
    activeIdx = 0;
    renderCmdResults();
    cmdModal.classList.remove('hidden');
    cmdInput.focus();
  };

  document.getElementById('cmdPaletteBtn')?.addEventListener('click', openCmdPalette);
  document.getElementById('cmdPaletteBackdrop')?.addEventListener('click', () => cmdModal?.classList.add('hidden'));
  cmdInput?.addEventListener('input', () => {
    activeIdx = 0;
    renderCmdResults();
  });
  cmdInput?.addEventListener('keydown', (e) => {
    const rows = cmdResults?._rows || [];
    if (e.key === 'ArrowDown') {
      e.preventDefault();
      activeIdx = (activeIdx + 1) % Math.max(1, rows.length);
      renderCmdResults();
    } else if (e.key === 'ArrowUp') {
      e.preventDefault();
      activeIdx = (activeIdx - 1 + Math.max(1, rows.length)) % Math.max(1, rows.length);
      renderCmdResults();
    } else if (e.key === 'Enter' && rows[activeIdx]) {
      e.preventDefault();
      rows[activeIdx].run();
    }
  });

  window.addEventListener('keydown', (e) => {
    if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
      e.preventDefault();
      if (cmdModal?.classList.contains('hidden')) openCmdPalette();
      else cmdModal?.classList.add('hidden');
    } else if (e.key === 'Escape') {
      cmdModal?.classList.add('hidden');
      templatesModal?.classList.add('hidden');
    }
  });
}
