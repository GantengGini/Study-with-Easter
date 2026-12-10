// StudywithEaster web frontend. All processing happens in the Java backend:
// this file only collects input, calls /api/... and shows the result.

const app = document.getElementById('app');
let status = { aiConfigured: false, model: '' };
let user = null;

/** Escapes text before it is placed inside HTML. */
function esc(v) {
  return String(v == null ? '' : v).replace(/[&<>"']/g,
    c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

/** Calls the Java API. Throws an Error with the custom exception name. */
async function api(path, data) {
  const options = data === undefined ? {} : {
    method: 'POST',
    headers: { 'X-StudyBuddy': '1', 'Content-Type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams(data).toString()
  };
  let reply;
  try {
    reply = await (await fetch('/api/' + path, options)).json();
  } catch (e) {
    throw new Error('Cannot reach the Java server. Is it still running?');
  }
  if (!reply.ok) {
    if (reply.error === 'AuthenticationException' && reply.message === 'please log in first.') {
      user = null;
      showLogin();
    }
    throw new Error(reply.error + ': ' + reply.message);
  }
  return reply;
}

function el(id) { return document.getElementById(id); }
function val(id) { return el(id).value; }

function banner(id, type, text) {
  const box = el(id);
  if (box) box.innerHTML = text ? `<div class="banner ${type}">${esc(text)}</div>` : '';
}

/** Runs an action when a button is clicked and shows any exception in a banner. */
function on(id, action, bannerId = 'msg') {
  const button = el(id);
  button.onclick = async event => {
    event.preventDefault();
    button.disabled = true;
    banner(bannerId, '', '');
    try {
      await action();
    } catch (e) {
      banner(bannerId, 'error', e.message);
    }
    button.disabled = false;
  };
}

function field(id, label, type = 'text', value = '') {
  return `<div><label for="${id}">${label}</label><input id="${id}" type="${type}" value="${esc(value)}"></div>`;
}

function select(id, label, options) {
  return `<div><label for="${id}">${label}</label><select id="${id}">` +
    options.map(o => `<option value="${esc(o[0])}">${esc(o[1])}</option>`).join('') + '</select></div>';
}

function table(headers, rows, empty = 'No records yet.') {
  if (!rows.length) return `<p class="muted">${empty}</p>`;
  return '<table><tr>' + headers.map(h => `<th>${h}</th>`).join('') + '</tr>' +
    rows.map(r => '<tr>' + r.map(c => `<td>${c}</td>`).join('') + '</tr>').join('') + '</table>';
}

function header(title, subtitle) {
  return `<h1>${title}</h1><p class="muted">${subtitle}</p><div id="msg"></div>`;
}

function aiPill() {
  return `<span class="pill ${status.aiConfigured ? 'on' : ''}">${status.aiConfigured ? 'AI online' : 'AI offline (no API key in config.txt)'}</span>`;
}

// ------------------------------------------------------------ wordmark
// "Study / with / Easter" in stacked italic serif lettering with a small pin flag,
// in the style of a classic golf club crest.
function wordmark() {
  return `<span class="wordmark" role="img" aria-label="StudywithEaster">
    <span class="wm-study">Study</span><span class="wm-with">with</span><span class="wm-easter">Easter</span>
    <svg class="wm-flag" viewBox="0 0 26 44" aria-hidden="true">
      <line x1="4" y1="3" x2="4" y2="42" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"/>
      <path d="M5 4 L24 10.5 L5 17 Z" fill="#f9c74f"/>
      <ellipse cx="4" cy="42" rx="4" ry="1.4" fill="currentColor" opacity=".45"/></svg></span>`;
}

// ------------------------------------------------------------ login / register
// The demo accounts are only shown on this computer, never on a shared public link.
function isLocal() {
  return ['localhost', '127.0.0.1', '[::1]'].includes(location.hostname);
}

function showLogin(message) {
  app.innerHTML = `<div class="login">
    <div class="brand"><div class="crest">${wordmark()}</div><p class="tagline">AI-powered smart quiz and study tutor.</p>
      <div class="badge">SDG 4 · Quality Education</div></div>
    <div class="formside"><form class="card" id="form"></form></div></div>`;
  loginForm(message);
}

function loginForm(message) {
  el('form').innerHTML = `<h3>Log in</h3>
    ${field('username', 'Username')}${field('password', 'Password', 'password')}
    <div id="msg"></div>
    <div class="row"><button id="login">Log in</button><button type="button" class="secondary" id="toRegister">Create account</button></div>
    ${isLocal() ? `<p class="muted">Demo: student1 / student123 · tutor1 / tutor123 · admin / admin123</p>` : `<p class="muted">New here? Click <b>Create account</b> to make a student account.</p>`}
    ${aiPill()}`;
  if (message) banner('msg', 'success', message);
  on('login', async () => {
    const reply = await api('login', { username: val('username'), password: val('password') });
    user = reply.user;
    showDashboard();
  });
  el('toRegister').onclick = () => registerForm();
}

function registerForm() {
  el('form').innerHTML = `<h3>Create a student account</h3>
    ${field('username', 'Username')}${field('password', 'Password', 'password')}
    ${field('confirm', 'Confirm password', 'password')}${field('fullName', 'Full name')}
    ${field('programme', 'Programme')}<div id="msg"></div>
    <div class="row"><button id="register">Create account</button><button type="button" class="secondary" id="back">Back</button></div>`;
  on('register', async () => {
    const reply = await api('register', {
      username: val('username'), password: val('password'), confirm: val('confirm'),
      fullName: val('fullName'), programme: val('programme')
    });
    loginForm(reply.message);
  });
  el('back').onclick = () => loginForm();
}

// ------------------------------------------------------------ dashboard shell
// The sidebar comes from user.features, which the Java backend fills with
// User.getFeatureList() (a different list for each subclass).
function showDashboard() {
  app.innerHTML = `<div class="layout">
    <nav><div class="logo">${wordmark()}</div>
      ${user.features.map(f => `<button data-page="${esc(f)}">${esc(f)}</button>`).join('')}</nav>
    <main><div class="top"><div><b>${esc(user.fullName)}</b> · ${esc(user.role)} · ${esc(user.details)}</div>
      <div>${aiPill()}<button class="secondary" id="logout">Log out</button></div></div>
      <div id="page"></div></main></div>`;
  app.querySelectorAll('nav button').forEach(b => b.onclick = () => openPage(b.dataset.page));
  el('logout').onclick = async () => { await api('logout', {}); user = null; showLogin(); };
  openPage(user.features[0]);
}

async function openPage(name) {
  app.querySelectorAll('nav button').forEach(b => b.classList.toggle('active', b.dataset.page === name));
  // A fresh container per visit, so a slow page cannot overwrite the next one.
  const old = el('page');
  const page = old.cloneNode(false);
  old.replaceWith(page);
  page.innerHTML = '<p class="muted">Loading...</p>';
  try {
    await PAGES[name](page);
  } catch (e) {
    page.innerHTML = `<div class="banner error">${esc(e.message)}</div>`;
  }
}

// ------------------------------------------------------------ student pages
async function dashboardPage(page) {
  const d = await api('student/dashboard');
  const study = await api('study/summary');
  let goal = d.goal;
  page.innerHTML = header('Dashboard', 'Your progress at a glance') + `
    <div class="stats">
      <div class="card"><div>Quizzes taken</div><div class="big">${d.attempts}</div></div>
      <div class="card"><div>Average score</div><div class="big">${d.average < 0 ? '–' : d.average + '%'}</div></div>
      <div class="card"><div>Studied this week</div><div class="big">${formatMinutes(d.studyWeek)}</div></div>
      <div class="card"><div>Study streak</div><div class="big">${d.streak} day${d.streak === 1 ? '' : 's'}</div></div>
      <div class="card"><div>Mistakes to review</div><div class="big">${d.dueReviews}</div>
        ${d.dueReviews ? '<button class="secondary" id="goReview">Review now</button>' : ''}</div>
    </div>
    ${golfCard(d.goal)}
    <div class="card"><h3>My countdowns</h3><div id="countdownList"></div>
      <div class="row">${field('cdTitle', 'Event name (e.g. SPM Bahasa Melayu paper)')}
        <div><label for="cdDate">Date</label><input id="cdDate" type="date" min="${localToday()}"></div>
        <button id="cdAdd">Add countdown</button></div><div id="cdMsg"></div></div>
    ${nudges(study)}
    <div class="card"><h3>Progress by subject</h3>
      ${d.subjects.map(s => `<div>${esc(s.name)} — ${s.average < 0 ? 'not attempted' : s.average + '% (' + s.attempts + ' attempt(s))'}</div>
        <div class="bar"><div style="width:${Math.max(0, s.average)}%"></div></div>`).join('')}</div>
    <div class="card"><h3>Leaderboard</h3>
      ${table(['#', 'Student', 'Average', 'Quizzes'], d.leaderboard.map((r, i) => [i + 1, esc(r.name), r.average + '%', r.attempts]))}</div>`;
  if (el('goReview')) el('goReview').onclick = () => openPage('Review Mistakes');
  setTimeout(() => updateGolf(el('golfBox'), d.studyToday, goal), 150);
  wireGoalForm(g => { goal = g; updateGolf(el('golfBox'), d.studyToday, goal); });
  const drawCountdowns = list => {
    el('countdownList').innerHTML = list.length ? list.map(c => `<div class="countdown">
        <div><div class="cdDays">${c.days === 0 ? 'Today!' : c.days + ' day' + (c.days === 1 ? '' : 's')}</div>
        <div><b>${esc(c.title)}</b> <span class="muted">${esc(c.date)}</span></div></div>
        <button class="secondary" data-id="${esc(c.id)}">Remove</button></div>`).join('')
      : '<p class="muted">No countdowns yet. Add one for your SPM papers or any other event.</p>';
    el('countdownList').querySelectorAll('button').forEach(b => b.onclick = async () => {
      try { drawCountdowns((await api('countdown/delete', { id: b.dataset.id })).countdowns); }
      catch (e) { banner('cdMsg', 'error', e.message); }
    });
  };
  drawCountdowns(d.countdowns);
  on('cdAdd', async () => {
    const r = await api('countdown/add', { title: val('cdTitle'), date: val('cdDate') });
    el('cdTitle').value = '';
    banner('cdMsg', 'success', r.message);
    drawCountdowns(r.countdowns);
  }, 'cdMsg');
}

/** Today as YYYY-MM-DD in the computer's own time zone. */
function localToday() {
  const d = new Date();
  return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0');
}

function formatMinutes(m) {
  if (m < 60) return m + ' min';
  return Math.floor(m / 60) + ' h' + (m % 60 ? ' ' + (m % 60) + ' min' : '');
}

/** Reminds the student about subjects they have studied before but not for 5+ days. */
function nudges(study) {
  const today = new Date(localToday());
  const stale = study.subjects.filter(s => s.last && (today - new Date(s.last)) / 86400000 >= 5);
  if (!stale.length) return '';
  return `<div class="banner info">${stale.map(s => `You haven't studied ${esc(s.name)} for ${Math.round((today - new Date(s.last)) / 86400000)} days.`).join('<br>')}</div>`;
}


let quizTimer = null;

async function quizPage(page) {
  const { subjects } = await api('subjects');
  page.innerHTML = header('Take a Quiz', 'Questions are shuffled by the Java backend') + `
    <div class="card"><div class="row">
      ${select('code', 'Subject', subjects.map(s => [s.code, `${s.code} – ${s.name} (${s.questions} questions)`]))}
      ${select('mode', 'Mode', [['shuffle', 'Shuffle – choose the number of questions'], ['spm', 'SPM paper – 40 questions, timed']])}
      <span id="countBox">${field('count', 'Number of questions', 'text', '10')}</span>
      <button id="start">Start</button></div>
      <p class="muted" id="modeHelp"></p></div>
    <div id="quiz"></div>`;
  const help = () => {
    const spm = val('mode') === 'spm';
    el('countBox').style.display = spm ? 'none' : '';
    el('modeHelp').textContent = spm
      ? '40 random questions ordered from easy to hard, with a countdown. Unanswered questions count as wrong, and the paper is submitted automatically when time runs out.'
      : 'Pick how many random questions you want. Every question must be answered.';
  };
  el('mode').onchange = help;
  help();
  on('start', async () => {
    stopTimer();
    el('quiz').innerHTML = '';
    runQuiz(await api('quiz/start', { code: val('code'), mode: val('mode'), count: val('count') }));
  });
}

function stopTimer() {
  if (quizTimer) clearInterval(quizTimer);
  quizTimer = null;
}

function runQuiz(quiz) {
  el('quiz').innerHTML = `<div class="card"><h3>${esc(quiz.subject)}${quiz.spm ? ' – SPM practice paper' : ''}</h3>
    ${quiz.spm ? `<div class="timer" id="timer"></div>` : ''}
    <p class="muted" id="progress"></p>
    ${quiz.questions.map((q, i) => `<p><b>${i + 1}. ${esc(q.text)}</b> <span class="muted">(${esc(q.difficulty)})</span></p>` +
      q.options.map((o, j) => `<label class="option"><input type="radio" name="q${i}" value="${'ABCD'[j]}">${'ABCD'[j]}) ${esc(o)}</label>`).join('')).join('')}
    <div id="quizMsg"></div><div class="row"><button class="success" id="submit">Submit ${quiz.spm ? 'paper' : 'quiz'}</button></div></div>`;
  const answers = () => quiz.questions.map((q, i) => {
    const chosen = document.querySelector(`input[name="q${i}"]:checked`);
    return chosen ? chosen.value : '';
  });
  const progress = () => {
    if (el('progress')) el('progress').textContent = `Answered ${answers().filter(a => a).length} of ${quiz.questions.length}`;
  };
  el('quiz').onchange = progress;
  progress();
  const submit = async () => {
    stopTimer();
    showResult(await api('quiz/submit', { answers: answers().join(',') }));
  };
  on('submit', async () => {
    const blank = answers().filter(a => !a).length;
    if (quiz.spm && blank && !confirm(`${blank} question(s) are unanswered and will be marked wrong. Submit now?`)) return;
    await submit();
  }, 'quizMsg');
  if (quiz.spm) {
    const end = Date.now() + quiz.minutes * 60000;
    const tick = async () => {
      const box = el('timer');
      if (!box) { stopTimer(); return; } // the student left this page
      const left = Math.max(0, Math.round((end - Date.now()) / 1000));
      box.textContent = `Time left: ${Math.floor(left / 60)}:${String(left % 60).padStart(2, '0')}`;
      box.classList.toggle('urgent', left <= 300);
      if (left === 0) {
        stopTimer();
        banner('quizMsg', 'info', 'Time is up – submitting your paper...');
        try { await submit(); } catch (e) { banner('quizMsg', 'error', e.message); }
      }
    };
    tick();
    quizTimer = setInterval(tick, 1000);
  }
}

function showResult(r) {
  el('quiz').innerHTML = `<div class="card"><h3>Your result</h3>
    <div class="big">${r.score} / ${r.total} (${r.percent}%)</div><p>${esc(r.feedback)}</p>
    ${table(['', 'Question', 'Your answer', 'Correct answer'],
      r.review.map(q => [q.ok ? '✅' : '❌', esc(q.text), esc(q.yours), esc(q.correct)]))}
    <div class="row"><button id="explain">Explain my mistakes (AI)</button></div>
    <div id="aiMsg"></div><pre id="explanation"></pre></div>`;
  if (r.score === r.total) {
    el('explain').parentElement.remove();
    return;
  }
  on('explain', async () => {
    banner('aiMsg', 'info', 'Asking the AI tutor...');
    showAI(await api('quiz/explain', {}), 'aiMsg', 'explanation');
  }, 'aiMsg');
}

/** Shows an AI reply, or the offline fallback with the caught AIServiceException. */
function showAI(reply, bannerId, textId) {
  if (!el(textId)) return; // the user has already left this page
  if (reply.ai) banner(bannerId, 'success', 'Answer from the AI (saved in ai_log.txt)');
  else banner(bannerId, 'warning', 'AI unavailable - ' + reply.warning + '\nShowing offline help instead.');
  el(textId).textContent = reply.text;
}

async function essayPage(page) {
  const { subjects } = await api('subjects');
  const essaySubjects = ['BM', 'BI', 'SEJ', 'MORAL']; // same as StudyService.ESSAY_SUBJECTS
  const list = subjects.filter(s => essaySubjects.includes(s.code));
  if (!list.length) throw new Error('None of the essay subjects (BM, BI, SEJ, MORAL) exist.');
  page.innerHTML = header('Essay Practice', 'SPM-style essay questions for BM, English, Sejarah and Pendidikan Moral') + `
    <div class="card"><div class="row">
      ${select('code', 'Subject', list.map(s => [s.code, s.name]))}
      <div><label for="prompt">Question</label><select id="prompt"></select></div>
      <button id="newq">New question (AI)</button></div>
      <pre id="promptText"></pre><p class="muted" id="promptInfo"></p>
      <label for="essay">Your answer</label><textarea id="essay" rows="16"></textarea>
      <p class="muted" id="wordCount">0 words</p>
      <div class="row"><button class="success" id="submitEssay">Submit for marking</button></div></div>
    <div id="essayResult"></div>
    <div class="card"><h3>My essays</h3><div id="essayHistory"></div></div>`;
  let prompts = [];
  const words = t => (t.trim() ? t.trim().split(/\s+/).length : 0);
  const showPrompt = () => {
    const p = prompts.find(x => x.id === val('prompt'));
    el('promptText').textContent = p ? p.text : 'No questions yet for this subject.';
    el('promptInfo').textContent = p ? `${p.type} · at least ${p.minWords} words · marked out of ${p.maxMarks}${p.source === 'AI' ? ' · AI-generated question' : ''}` : '';
  };
  const loadPrompts = async (selectId) => {
    prompts = (await api('essay/prompts?code=' + encodeURIComponent(val('code')))).prompts;
    el('prompt').innerHTML = prompts.map(p => `<option value="${esc(p.id)}">${esc(p.id)} – ${esc(p.type)}: ${esc(p.text.split('\n')[0].slice(0, 60))}…</option>`).join('');
    if (selectId) el('prompt').value = selectId;
    showPrompt();
  };
  const loadHistory = async () => {
    const { essays } = await api('essay/history');
    el('essayHistory').innerHTML = table(['Date', 'Subject', 'Words', 'Mark', 'Marked by', 'Details'], essays.map(e =>
      [esc(e.date), esc(e.subjectName), e.words, `${e.score} / ${e.maxMarks}` + (e.tutorScore >= 0 ? `<br>Tutor: ${e.tutorScore} / ${e.maxMarks}` : ''), e.source === 'AI' ? 'AI' : 'Offline estimate',
       `<details><summary>View</summary><p><b>Question</b></p><pre>${esc(e.prompt)}</pre><p><b>Your answer</b></p><pre>${esc(e.essay)}</pre><p><b>Feedback</b></p><pre>${esc(e.feedback)}</pre>${e.tutorComment ? `<p><b>Tutor comment</b></p><pre>${esc(e.tutorComment)}</pre>` : ''}</details>`]));
  };
  el('code').onchange = () => loadPrompts().catch(e => banner('msg', 'error', e.message));
  el('prompt').onchange = showPrompt;
  el('essay').oninput = () => { el('wordCount').textContent = words(val('essay')) + ' words'; };
  on('newq', async () => {
    banner('msg', 'info', 'Asking the AI for a new question...');
    const { prompt } = await api('essay/generate', { code: val('code') });
    await loadPrompts(prompt.id);
    banner('msg', 'success', 'New question ' + prompt.id + ' added (saved in data/essays.txt).');
  });
  on('submitEssay', async () => {
    banner('msg', 'info', 'Marking your essay...');
    const r = await api('essay/submit', { id: val('prompt'), essay: val('essay') });
    const e = r.submission;
    if (r.ai) banner('msg', 'success', 'Marked by the AI (saved in ai_log.txt)');
    else banner('msg', 'warning', 'AI unavailable – showing an offline estimate instead.');
    el('essayResult').innerHTML = `<div class="card"><h3>Your mark</h3>
      <div class="big">${e.score} / ${e.maxMarks} (${e.percent}%)</div>
      <p class="muted">${e.words} words · ${r.ai ? 'marked by the AI' : 'offline estimate'} · practice mark, not an official SPM grade</p>
      <pre>${esc(e.feedback)}</pre></div>`;
    await loadHistory();
  });
  await loadPrompts();
  await loadHistory();
}

// ------------------------------------------------------------ study methods
let studyTimer = null;

const METHODS = [
  ['Pomodoro technique', 'Study in focused 25-minute blocks with a 5-minute break, and a longer 15-minute break after every 4 blocks. Good for staying focused and avoiding burnout.', 'pomodoro'],
  ['Feynman technique', 'Explain a topic in simple words as if teaching a younger student. Wherever you get stuck is a gap in your understanding. The AI checks your explanation.', 'feynman'],
  ['Active recall (blurting)', 'Close your notes and write down everything you remember about a topic, then check what you missed. Retrieving information makes memory stronger than re-reading.', 'blurting'],
  ['Spaced repetition', 'Review your mistakes at growing intervals (1, 3, 7 then 14 days). StudywithEaster schedules this for you from the questions you got wrong.', 'review'],
  ['Timed practice', 'Do a full 40-question SPM-style paper under time pressure to build exam speed and stamina.', 'paper']
];

async function studyMethodsPage(page) {
  const { subjects } = await api('subjects');
  const subjectOptions = subjects.map(s => [s.code, s.name]);
  const first = await api('study/summary');
  let todayMinutes = first.today;
  let goal = first.goal;
  page.innerHTML = header('Study Methods', 'Proven techniques with a focus timer that records your study time') + `
    ${golfCard(goal)}
    <div class="methods">${METHODS.map(m => `<div class="card method"><h3>${m[0]}</h3><p>${m[1]}</p>
      <button class="secondary" data-go="${m[2]}">${m[2] === 'review' ? 'Open Review Mistakes' : m[2] === 'paper' ? 'Open Take a Quiz' : 'Use this method'}</button></div>`).join('')}</div>

    <div class="card" id="timerCard"><h3>Focus timer</h3><div class="row">
      ${select('tSubject', 'Subject', subjectOptions)}
      ${select('tMethod', 'Method', [['POMODORO', 'Pomodoro (25 min focus / 5 min break)'], ['CUSTOM', 'Custom length']])}
      <span id="customBox">${field('tMinutes', 'Minutes (1-720)', 'number', '45')}</span></div>
      <div class="clock" id="clock">25:00</div><div class="muted" id="phase">Ready to focus</div>
      <div class="row"><button id="tStart">Start</button><button class="secondary" id="tPause">Pause</button>
        <button class="secondary" id="tReset">Reset</button><button class="success" id="tSave">Finish &amp; save now</button></div>
      <div id="timerMsg"></div></div>

    <div class="card" id="feynmanCard"><h3>Feynman technique &amp; active recall</h3><div class="row">
      ${select('fMode', 'Method', [['FEYNMAN', 'Feynman – explain it simply'], ['BLURTING', 'Blurting – write all you remember']])}
      ${select('fSubject', 'Subject', subjectOptions)}${field('fTopic', 'Topic (e.g. Osmosis, Malayan Union)')}</div>
      <label for="fText" id="fLabel">Your explanation</label><textarea id="fText" rows="10"></textarea>
      <p class="muted" id="fWords">0 words</p>
      <div class="row"><button id="fCheck">Check with AI</button></div><div id="fMsg"></div><pre id="fResult"></pre></div>

    <div class="card"><h3>My study time</h3><div id="studyStats"></div></div>`;

  // ---- method buttons
  page.querySelectorAll('[data-go]').forEach(b => b.onclick = () => {
    const go = b.dataset.go;
    if (go === 'review') return openPage('Review Mistakes');
    if (go === 'paper') return openPage('Take a Quiz');
    if (go === 'pomodoro') { el('tMethod').value = 'POMODORO'; el('tMethod').onchange(); el('timerCard').scrollIntoView({ behavior: 'smooth' }); }
    else { el('fMode').value = go === 'blurting' ? 'BLURTING' : 'FEYNMAN'; el('fMode').onchange(); el('feynmanCard').scrollIntoView({ behavior: 'smooth' }); }
  });

  // ---- focus timer (times are measured with Date.now so a busy browser tab stays accurate)
  const t = { phase: 'focus', running: false, endsAt: 0, left: 25 * 60, round: 0, focusSeconds: 25 * 60 };
  const fmt = s => `${String(Math.floor(s / 60)).padStart(2, '0')}:${String(s % 60).padStart(2, '0')}`;
  const focusLength = () => el('tMethod').value === 'POMODORO' ? 25 : Math.max(1, Math.min(720, parseInt(val('tMinutes'), 10) || 0));
  const draw = () => {
    if (!el('clock')) return;
    el('clock').textContent = fmt(t.left);
    el('clock').classList.toggle('break', t.phase !== 'focus');
    el('phase').textContent = t.phase === 'focus'
      ? (t.running ? 'Focus time' : 'Ready to focus') + (el('tMethod').value === 'POMODORO' ? ` · round ${t.round + 1} of 4` : '')
      : (t.phase === 'long' ? 'Long break – stretch, drink water' : 'Short break');
    document.title = t.running ? `${fmt(t.left)} · StudywithEaster` : 'StudywithEaster';
  };
  const resetFocus = () => {
    t.phase = 'focus'; t.running = false; t.focusSeconds = focusLength() * 60; t.left = t.focusSeconds; draw();
  };
  const save = async minutes => {
    const r = await api('study/log', { code: val('tSubject'), method: val('tMethod'), minutes });
    banner('timerMsg', 'success', r.message + ' Keep it up!');
    await loadStats();
  };
  const tick = async () => {
    if (!el('clock')) { clearInterval(studyTimer); studyTimer = null; document.title = 'StudywithEaster'; return; }
    if (!t.running) return;
    t.left = Math.max(0, Math.round((t.endsAt - Date.now()) / 1000));
    draw();
    if (t.phase === 'focus') updateGolf(el('golfBox'), todayMinutes + (t.focusSeconds - t.left) / 60, goal, true);
    if (t.left > 0) return;
    t.running = false;
    beep();
    if (t.phase === 'focus') {
      try { await save(Math.round(t.focusSeconds / 60)); } catch (e) { banner('timerMsg', 'error', e.message); }
      if (el('tMethod').value === 'POMODORO') {
        t.round++;
        t.phase = t.round % 4 === 0 ? 'long' : 'short';
        t.left = (t.phase === 'long' ? 15 : 5) * 60;
        t.endsAt = Date.now() + t.left * 1000;
        t.running = true; // breaks start on their own
      } else {
        resetFocus();
      }
    } else {
      if (t.round % 4 === 0) t.round = 0;
      resetFocus();
      banner('timerMsg', 'info', 'Break over – press Start for the next focus block.');
    }
    draw();
  };
  el('tMethod').onchange = () => { el('customBox').style.display = val('tMethod') === 'CUSTOM' ? '' : 'none'; t.round = 0; resetFocus(); };
  el('tMinutes').oninput = () => { if (!t.running && t.phase === 'focus') resetFocus(); };
  el('tStart').onclick = () => {
    if (t.running) return;
    if (t.phase === 'focus' && t.left === t.focusSeconds) t.focusSeconds = focusLength() * 60, t.left = t.focusSeconds;
    t.endsAt = Date.now() + t.left * 1000; t.running = true; banner('timerMsg', '', ''); draw();
  };
  el('tPause').onclick = () => { t.running = false; draw(); };
  el('tReset').onclick = () => { t.round = 0; resetFocus(); };
  on('tSave', async () => {
    if (t.phase !== 'focus') throw new Error('You are on a break – nothing to save.');
    const done = Math.floor((t.focusSeconds - t.left) / 60);
    if (done < 1) throw new Error('Study for at least 1 minute before saving.');
    t.running = false;
    await save(done);
    resetFocus();
  }, 'timerMsg');
  if (studyTimer) clearInterval(studyTimer);
  studyTimer = setInterval(tick, 500);
  el('tMethod').onchange();

  // ---- Feynman / blurting
  const words = s => (s.trim() ? s.trim().split(/\s+/).length : 0);
  el('fMode').onchange = () => {
    el('fLabel').textContent = val('fMode') === 'BLURTING'
      ? 'Close your notes. Write everything you remember about the topic'
      : 'Explain the topic in simple words, as if teaching a Form 1 student';
  };
  el('fMode').onchange();
  el('fText').oninput = () => { el('fWords').textContent = words(val('fText')) + ' words'; };
  on('fCheck', async () => {
    banner('fMsg', 'info', 'Asking the AI to check your work...');
    showAI(await api('study/check', { mode: val('fMode'), code: val('fSubject'), topic: val('fTopic'), text: val('fText') }), 'fMsg', 'fResult');
  }, 'fMsg');

  wireGoalForm(g => { goal = g; updateGolf(el('golfBox'), todayMinutes, goal); });

  // ---- statistics
  async function loadStats() {
    const s = await api('study/summary');
    if (!el('studyStats')) return;
    todayMinutes = s.today;
    goal = s.goal;
    updateGolf(el('golfBox'), todayMinutes, goal);
    const max = Math.max(1, ...s.subjects.map(x => x.week));
    el('studyStats').innerHTML = `<div class="stats">
        <div class="card"><div>Today</div><div class="big">${formatMinutes(s.today)}</div></div>
        <div class="card"><div>Last 7 days</div><div class="big">${formatMinutes(s.week)}</div></div>
        <div class="card"><div>Streak</div><div class="big">${s.streak} day${s.streak === 1 ? '' : 's'}</div></div></div>
      <h3>Last 7 days by subject</h3>
      ${s.subjects.map(x => `<div>${esc(x.name)} — ${formatMinutes(x.week)}${x.last ? ` <span class="muted">(last studied ${esc(x.last)})</span>` : ''}</div>
        <div class="bar"><div style="width:${Math.round(x.week * 100 / max)}%"></div></div>`).join('')}
      <h3>Recent sessions</h3>
      ${table(['When', 'Subject', 'Method', 'Minutes'], s.recent.map(r => [esc(r.date), esc(r.subject), esc(r.method), r.minutes]), 'No sessions yet – start the focus timer.')}`;
  }
  await loadStats();
}

/** Short tone when a timer phase ends. */
function beep() {
  try {
    const ctx = new (window.AudioContext || window.webkitAudioContext)();
    const osc = ctx.createOscillator();
    osc.frequency.value = 880;
    osc.connect(ctx.destination);
    osc.start();
    osc.stop(ctx.currentTime + 0.4);
  } catch (e) { /* sound is optional */ }
}

// ------------------------------------------------------------ review my mistakes
async function reviewPage(page) {
  page.innerHTML = header('Review Mistakes', 'Spaced repetition: questions you got wrong come back after 1, 3, 7 and 14 days until you master them') + `
    <div class="card" id="reviewTable"></div><div id="quiz"></div>`;
  const { subjects } = await api('review/summary');
  const rows = subjects.filter(s => s.due + s.learning + s.mastered > 0);
  el('reviewTable').innerHTML = table(['Subject', 'Due today', 'Waiting', 'Mastered', ''], rows.map(s =>
    [esc(s.name), s.due, s.learning, s.mastered, s.due ? `<button data-code="${esc(s.code)}">Review ${Math.min(s.due, 20)}</button>` : '<span class="muted">Nothing due</span>']),
    'No mistakes yet. Questions you answer wrongly in any quiz will appear here.');
  el('reviewTable').querySelectorAll('button').forEach(b => b.onclick = async () => {
    try {
      stopTimer();
      runQuiz(await api('review/start', { code: b.dataset.code }));
      el('quiz').scrollIntoView({ behavior: 'smooth' });
    } catch (e) { banner('msg', 'error', e.message); }
  });
}

// ------------------------------------------------------------ tutor: student essays
async function tutorEssaysPage(page) {
  page.innerHTML = header('Student Essays', 'Essays written for the subjects you own. Read the AI feedback and give your own mark.') + '<div id="essayList"></div>';
  async function load() {
    const { essays } = await api('tutor/essays');
    const box = el('essayList');
    if (!box) return;
    box.innerHTML = essays.length ? essays.map(({ student, essay: e }) => `<div class="card">
        <h3>${esc(student)} · ${esc(e.subjectName)} <span class="muted">${esc(e.date)} · ${e.words} words</span></h3>
        <p>${e.source === 'AI' ? 'AI mark' : 'Offline estimate'}: <b>${e.score} / ${e.maxMarks}</b>
          ${e.tutorScore >= 0 ? ` · Your mark: <b>${e.tutorScore} / ${e.maxMarks}</b>` : ' · <span class="muted">not marked by you yet</span>'}</p>
        <details><summary>Question, essay and AI feedback</summary>
          <p><b>Question</b></p><pre>${esc(e.prompt)}</pre><p><b>Essay</b></p><pre>${esc(e.essay)}</pre>
          <p><b>AI feedback</b></p><pre>${esc(e.feedback)}</pre></details>
        <div class="row">
          <div style="max-width:140px"><label>Your mark (0-${e.maxMarks})</label><input type="number" min="0" max="${e.maxMarks}" id="score_${esc(e.id)}" value="${e.tutorScore >= 0 ? e.tutorScore : ''}"></div>
          <div><label>Comment for the student</label><input id="comment_${esc(e.id)}" value="${esc(e.tutorComment)}"></div>
          <button data-id="${esc(e.id)}">Save mark</button></div></div>`).join('')
      : '<div class="card"><p class="muted">No essays yet for your subjects.</p></div>';
    box.querySelectorAll('button[data-id]').forEach(b => b.onclick = async () => {
      const id = b.dataset.id;
      try {
        const r = await api('tutor/essay/review', { id, score: el('score_' + id).value, comment: el('comment_' + id).value });
        banner('msg', 'success', r.message);
        await load();
      } catch (e) { banner('msg', 'error', e.message); }
    });
  }
  await load();
}

async function historyPage(page) {
  const { attempts } = await api('student/history');
  page.innerHTML = header('Quiz History', 'Loaded from data/attempts.txt') + `<div class="card">
    ${table(['ID', 'Date', 'Subject', 'Score', '%'],
      attempts.map(a => [esc(a.id), esc(a.date), esc(a.subjectName), `${a.score} / ${a.total}`, a.percent + '%']))}</div>`;
}

async function tutorChatPage(page) {
  const { subjects } = await api('subjects');
  page.innerHTML = header('AI Tutor', 'Chat with your tutor') + `<div class="card">
    ${select('code', 'Subject', [['', 'Any subject'], ...subjects.map(s => [s.code, s.name])])}
    <div id="chat"></div>
    <label for="question">Your message</label><textarea id="question" rows="2"></textarea>
    <div class="row"><button id="ask">Send</button><button id="newchat">New chat</button></div></div>`;
  let fresh = true;
  const bubble = (who, text) =>
    el('chat').insertAdjacentHTML('beforeend', `<div class="bubble ${who}">${esc(text)}</div>`);
  on('ask', async () => {
    const question = val('question');
    const reply = await api('ai/tutor', { code: val('code'), question, fresh });
    bubble('me', question);
    bubble('bot', reply.ai ? reply.text : reply.warning + '\n\n' + reply.text);
    el('question').value = '';
    if (reply.ai) fresh = false;
  });
  on('newchat', async () => {
    el('chat').innerHTML = '';
    fresh = true;
  });
}

async function plannerPage(page) {
  let current = null;
  page.innerHTML = header('Study Planner', 'A plan based on your weakest subjects') + `<div class="card"><div class="row">
    ${field('days', 'Days until exam (1-30)', 'text', '5')}${field('hours', 'Hours per day (1-12)', 'text', '2')}
    ${field('goal', 'Goal (optional)')}<button id="generate">Generate plan</button></div></div>
    <div class="card"><pre id="plan">Your plan will appear here.</pre>
    <div class="row"><button class="success" id="save">Save plan</button></div></div>
    <div class="card"><h3>Saved plans</h3><div id="saved"></div></div>`;
  async function loadSaved() {
    const { plans } = await api('plans');
    el('saved').innerHTML = table(['Created', 'Source', 'Days', 'Plan'], plans.map(p =>
      [esc(p.createdAt), esc(p.source), p.days, `<details><summary>View</summary><pre>${esc(p.text)}</pre></details>`]));
  }
  on('generate', async () => {
    banner('msg', 'info', 'Building your plan...');
    current = await api('plan/generate', { days: val('days'), hours: val('hours'), goal: val('goal') });
    showAI(current, 'msg', 'plan');
  });
  on('save', async () => {
    if (!current) throw new Error('Generate a plan first.');
    const reply = await api('plan/save', { days: current.days, source: current.source, text: current.text });
    banner('msg', 'success', reply.message);
    current = null;
    await loadSaved();
  });
  await loadSaved();
}

function reportPage(title, path) {
  return async page => {
    page.innerHTML = header(title, 'The report is also saved in the reports/ folder') + `<div class="card">
      <div class="row"><button id="make">Generate report</button></div><pre class="wide" id="report"></pre></div>`;
    on('make', async () => {
      const r = await api(path, {});
      el('report').textContent = r.text;
      banner('msg', 'success', 'Saved to ' + r.file);
    });
  };
}

async function accountPage(page) {
  page.innerHTML = header('Account', esc(user.summary)) + `<div class="card" style="max-width:420px"><h3>Change password</h3>
    ${field('current', 'Current password', 'password')}${field('password', 'New password', 'password')}
    ${field('confirm', 'Confirm new password', 'password')}
    <div class="row"><button id="change">Change password</button></div></div>`;
  on('change', async () => {
    const r = await api('password', { current: val('current'), password: val('password'), confirm: val('confirm') });
    banner('msg', 'success', r.message);
  });
}

// ------------------------------------------------------------ tutor pages
async function mySubjectsPage(page) {
  page.innerHTML = header('My Subjects', 'Subjects you own') + `<div class="card" id="list"></div>
    <div class="card"><h3>Add subject</h3><div class="row">${field('code', 'Code')}${field('name', 'Name')}
    ${field('description', 'Description')}<button id="add">Add subject</button></div></div>`;
  async function load() {
    const { subjects } = await api('tutor/subjects');
    el('list').innerHTML = table(['Code', 'Name', 'Description', 'Questions'],
      subjects.map(s => [esc(s.code), esc(s.name), esc(s.description), s.questions]), 'You have no subjects yet.');
  }
  on('add', async () => {
    const r = await api('tutor/subject/add', { code: val('code'), name: val('name'), description: val('description') });
    banner('msg', 'success', r.message);
    await load();
  });
  await load();
}

async function bankPage(page) {
  const { subjects } = await api('tutor/subjects');
  page.innerHTML = header('Question Bank', 'Search and delete your questions') + `<div class="card"><div class="row">
    ${select('code', 'Subject', [['', 'All my subjects'], ...subjects.map(s => [s.code, s.name])])}
    ${field('q', 'Search text')}<button id="search">Search</button></div></div>
    <div class="card" id="list"></div>
    <div class="card"><div class="row">${field('delId', 'Question ID to delete')}<button class="danger" id="delete">Delete</button></div></div>`;
  async function load() {
    const { questions } = await api('tutor/questions?' + new URLSearchParams({ code: val('code'), q: val('q') }));
    el('list').innerHTML = table(['ID', 'Subject', 'Question', 'Answer', 'Level', 'Source'], questions.map(q =>
      [esc(q.id), esc(q.subject), esc(q.text), esc(q.answer + ') ' + q.options['ABCD'.indexOf(q.answer)]),
        esc(q.difficulty), esc(q.source)]));
  }
  on('search', load);
  on('delete', async () => {
    const id = val('delId').trim();
    if (id && !confirm('Delete question ' + id + '?')) return;
    const r = await api('question/delete', { id });
    banner('msg', 'success', r.message);
    await load();
  });
  await load();
}

const LEVELS = [['EASY', 'EASY'], ['MEDIUM', 'MEDIUM'], ['HARD', 'HARD']];

async function addQuestionPage(page) {
  const { subjects } = await api('subjects');
  page.innerHTML = header('Add Question', 'You can only add to subjects you own') + `<div class="card">
    <div class="row">${select('code', 'Subject', subjects.map(s => [s.code, `${s.name} (${s.tutorName})`]))}
    ${select('difficulty', 'Difficulty', LEVELS)}
    ${select('answer', 'Correct answer', [['A', 'A'], ['B', 'B'], ['C', 'C'], ['D', 'D']])}</div>
    <label for="text">Question</label><textarea id="text" rows="2"></textarea>
    <div class="row">${field('a', 'Option A')}${field('b', 'Option B')}</div>
    <div class="row">${field('c', 'Option C')}${field('d', 'Option D')}</div>
    <div class="row"><button id="add">Add question</button></div></div>`;
  on('add', async () => {
    const data = {};
    ['code', 'difficulty', 'answer', 'text', 'a', 'b', 'c', 'd'].forEach(k => data[k] = val(k));
    const r = await api('question/add', data);
    banner('msg', 'success', r.message);
    ['text', 'a', 'b', 'c', 'd'].forEach(k => el(k).value = '');
  });
}

async function generatorPage(page) {
  const { subjects } = await api('tutor/subjects');
  page.innerHTML = header('AI Question Generator', 'Review the drafts, then add the ones you want') + `<div class="card">
    <div class="row">${select('code', 'Subject', subjects.map(s => [s.code, s.name]))}${field('topic', 'Topic')}</div>
    <div class="row">${field('count', 'How many (1-5)', 'text', '3')}${select('difficulty', 'Difficulty', LEVELS)}
    <button id="generate">Generate with AI</button></div></div><div id="drafts"></div>`;
  on('generate', async () => {
    banner('msg', 'info', 'Asking the AI to write questions...');
    el('drafts').innerHTML = '';
    const { drafts } = await api('ai/generate', {
      code: val('code'), topic: val('topic'), count: val('count'), difficulty: val('difficulty')
    });
    banner('msg', 'success', drafts.length + ' draft(s) ready.');
    el('drafts').innerHTML = `<div class="card">${table(['Add', 'Question', 'Options', 'Answer'], drafts.map((q, i) =>
      [`<input type="checkbox" class="pick" value="${i}" checked style="width:auto">`, esc(q.text),
        q.options.map((o, j) => 'ABCD'[j] + ') ' + esc(o)).join('<br>'), esc(q.answer)]))}
      <div class="row"><button class="success" id="accept">Add ticked questions to bank</button></div></div>`;
    on('accept', async () => {
      const indexes = [...document.querySelectorAll('.pick:checked')].map(c => c.value).join(',');
      const r = await api('ai/accept', { indexes });
      banner('msg', 'success', r.message);
      el('drafts').innerHTML = '';
    });
  });
}

// ------------------------------------------------------------ admin pages
async function usersPage(page) {
  page.innerHTML = header('Users', 'Manage accounts') + `<div class="card" id="list"></div>
    <div class="card"><h3>Create user</h3><div class="row">
      ${select('role', 'Role', [['STUDENT', 'STUDENT'], ['TUTOR', 'TUTOR'], ['ADMIN', 'ADMIN']])}
      ${field('username', 'Username')}${field('password', 'Password', 'password')}</div>
      <div class="row">${field('fullName', 'Full name')}${field('extra', 'Programme / Department')}
      <button id="create">Create</button></div></div>
    <div class="card"><h3>Delete user or reset password</h3><div class="row">${field('target', 'Username')}
      ${field('newPassword', 'New password', 'password')}<button id="reset">Reset password</button>
      <button class="danger" id="delete">Delete user</button></div></div>`;
  async function load() {
    const { users } = await api('admin/users');
    el('list').innerHTML = table(['Username', 'Full name', 'Role', 'Details'],
      users.map(u => [esc(u.username), esc(u.fullName), esc(u.role), esc(u.details)]));
  }
  on('create', async () => {
    const data = {};
    ['role', 'username', 'password', 'fullName', 'extra'].forEach(k => data[k] = val(k));
    const r = await api('admin/user/create', data);
    banner('msg', 'success', r.message);
    await load();
  });
  on('reset', async () => {
    const r = await api('admin/user/reset', { username: val('target'), password: val('newPassword') });
    banner('msg', 'success', r.message);
  });
  on('delete', async () => {
    const username = val('target').trim();
    if (username && !confirm('Delete user ' + username + '?')) return;
    const r = await api('admin/user/delete', { username });
    banner('msg', 'success', r.message);
    await load();
  });
  await load();
}

async function adminSubjectsPage(page) {
  const first = await api('admin/subjects');
  page.innerHTML = header('Subjects', 'Reassign or delete subjects') + `<div class="card" id="list"></div>
    <div class="card"><div class="row">${field('code', 'Subject code')}
    ${select('tutor', 'New tutor', first.tutors.map(t => [t.username, t.fullName]))}
    <button id="reassign">Reassign</button><button class="danger" id="delete">Delete subject</button></div></div>`;
  function draw(data) {
    el('list').innerHTML = table(['Code', 'Name', 'Tutor', 'Questions'],
      data.subjects.map(s => [esc(s.code), esc(s.name), esc(s.tutorName), s.questions]));
  }
  draw(first);
  on('reassign', async () => {
    const r = await api('admin/subject/reassign', { code: val('code'), tutor: val('tutor') });
    banner('msg', 'success', r.message);
    draw(await api('admin/subjects'));
  });
  on('delete', async () => {
    const code = val('code').trim();
    if (code && !confirm('Delete subject ' + code + ' and all its questions?')) return;
    const r = await api('admin/subject/delete', { code });
    banner('msg', 'success', r.message);
    draw(await api('admin/subjects'));
  });
}

async function aiLogPage(page) {
  const { text } = await api('admin/ailog');
  page.innerHTML = header('AI Log', 'Recent lines of data/ai_log.txt') + `<div class="card"><pre>${esc(text || 'The log is empty.')}</pre></div>`;
}

// Page names match User.getFeatureList() in Java.
const PAGES = {
  'Dashboard': dashboardPage,
  'Take a Quiz': quizPage,
  'Review Mistakes': reviewPage,
  'Quiz History': historyPage,
  'Study Methods': studyMethodsPage,
  'Essay Practice': essayPage,
  'AI Tutor': tutorChatPage,
  'Study Planner': plannerPage,
  'Reports': reportPage('Reports', 'report/student'),
  'My Subjects': mySubjectsPage,
  'Question Bank': bankPage,
  'Add Question': addQuestionPage,
  'AI Question Generator': generatorPage,
  'Student Essays': tutorEssaysPage,
  'Class Report': reportPage('Class Report', 'report/class'),
  'Users': usersPage,
  'Subjects': adminSubjectsPage,
  'System Report': reportPage('System Report', 'report/system'),
  'AI Log': aiLogPage,
  'Account': accountPage
};

(async function start() {
  try {
    status = await api('status');
    user = status.user;
  } catch (e) {
    app.innerHTML = `<div class="banner error">${esc(e.message)}</div>`;
    return;
  }
  if (user) showDashboard();
  else showLogin();
})();
