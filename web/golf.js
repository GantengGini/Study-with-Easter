// StudywithEaster "Today's putt" – a motivational golf animation.
// The more minutes a student studies today, the closer the ball rolls to the hole.
// When today's study time reaches the daily goal, the ball drops into the cup.
// This file only draws; the minutes and the goal come from the Java backend.

const GOLF = { startX: 118, holeX: 548, groundY: 138 };

/** Returns the SVG markup for the putting green. */
function golfMarkup() {
  return `<div class="golf">
    <svg viewBox="0 0 640 190" role="img" aria-label="Golf ball rolling towards the hole as you study">
      <defs>
        <linearGradient id="gSky" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#cfe9d4"/><stop offset="1" stop-color="#e8f5e9"/></linearGradient>
        <linearGradient id="gGreen" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#4caf50"/><stop offset="1" stop-color="#2e7d32"/></linearGradient>
        <radialGradient id="gBall" cx=".35" cy=".35" r=".7"><stop offset="0" stop-color="#ffffff"/><stop offset="1" stop-color="#d9d9d9"/></radialGradient>
        <pattern id="gStripes" width="60" height="190" patternUnits="userSpaceOnUse">
          <rect width="30" height="190" fill="rgba(255,255,255,.06)"/></pattern>
      </defs>
      <rect width="640" height="190" rx="14" fill="url(#gSky)"/>
      <ellipse cx="320" cy="160" rx="330" ry="62" fill="url(#gGreen)"/>
      <ellipse cx="320" cy="160" rx="330" ry="62" fill="url(#gStripes)"/>
      <!-- aiming line -->
      <line x1="${GOLF.startX}" y1="${GOLF.groundY + 2}" x2="${GOLF.holeX}" y2="${GOLF.groundY + 2}" stroke="rgba(255,255,255,.35)" stroke-width="2" stroke-dasharray="4 8"/>
      <!-- hole and flag -->
      <ellipse cx="${GOLF.holeX}" cy="${GOLF.groundY + 3}" rx="15" ry="5" fill="#0b1f0d"/>
      <line x1="${GOLF.holeX}" y1="${GOLF.groundY + 2}" x2="${GOLF.holeX}" y2="40" stroke="#f5f5f5" stroke-width="3"/>
      <g class="golf-flag"><path d="M${GOLF.holeX + 1} 40 L${GOLF.holeX + 42} 52 L${GOLF.holeX + 1} 64 Z" fill="#e53935"/></g>
      <!-- golfer -->
      <g class="golfer" transform="translate(70 0)">
        <ellipse cx="0" cy="142" rx="20" ry="4" fill="rgba(0,0,0,.18)"/>
        <line x1="-7" y1="141" x2="-2" y2="104" stroke="#263238" stroke-width="6" stroke-linecap="round"/>
        <line x1="7" y1="141" x2="3" y2="104" stroke="#263238" stroke-width="6" stroke-linecap="round"/>
        <path d="M-9 104 Q-12 80 0 70 Q12 80 9 104 Z" fill="#1565c0"/>
        <circle cx="2" cy="60" r="9" fill="#f2c49b"/>
        <path d="M-8 56 Q2 44 12 56 L16 57 L-8 57 Z" fill="#fbc02d"/>
        <g class="putter">
          <line x1="2" y1="76" x2="30" y2="138" stroke="#90a4ae" stroke-width="3" stroke-linecap="round"/>
          <line x1="2" y1="76" x2="16" y2="100" stroke="#f2c49b" stroke-width="5" stroke-linecap="round"/>
          <rect x="24" y="135" width="16" height="6" rx="2" fill="#455a64"/>
        </g>
      </g>
      <!-- ball -->
      <g class="golf-ball" style="transform: translateX(0px)">
        <ellipse class="ball-shadow" cx="${GOLF.startX}" cy="${GOLF.groundY + 4}" rx="7" ry="2" fill="rgba(0,0,0,.25)"/>
        <g class="ball-spin" style="transform-origin: ${GOLF.startX}px ${GOLF.groundY - 4}px">
          <circle cx="${GOLF.startX}" cy="${GOLF.groundY - 4}" r="7" fill="url(#gBall)" stroke="#bdbdbd" stroke-width=".8"/>
          <circle cx="${GOLF.startX - 2}" cy="${GOLF.groundY - 6}" r="1" fill="#c7c7c7"/>
          <circle cx="${GOLF.startX + 2}" cy="${GOLF.groundY - 3}" r="1" fill="#c7c7c7"/>
        </g>
      </g>
      <text class="golf-cheer" x="${GOLF.holeX - 10}" y="28" text-anchor="end">In the hole! Daily goal reached</text>
    </svg>
    <div class="golf-caption"><b class="golf-minutes"></b><span class="golf-left"></span></div>
    <div class="bar golf-bar"><div></div></div>
  </div>`;
}

/**
 * Moves the ball for the given study time.
 *
 * @param box     element containing golfMarkup()
 * @param minutes minutes studied today (may include a running timer)
 * @param goal    daily goal in minutes
 * @param quiet   true for small live updates from the running timer (no putting swing)
 */
function updateGolf(box, minutes, goal, quiet) {
  if (!box || !box.querySelector('.golf-ball')) return;
  const progress = Math.max(0, Math.min(1, minutes / Math.max(1, goal)));
  const done = progress >= 1;
  // Before the goal the ball stops just short of the cup; at the goal it reaches the hole.
  const distance = (GOLF.holeX - GOLF.startX) * (done ? 1 : progress * 0.94);
  const previous = parseFloat(box.dataset.distance || '0');
  const ball = box.querySelector('.golf-ball');
  ball.style.transform = `translateX(${distance}px)`;
  box.querySelector('.ball-spin').style.transform = `rotate(${distance * 8}deg)`;
  box.dataset.distance = distance;

  // The golfer takes a putt when the ball moves forward (not on every tick of a running timer).
  if (!quiet && distance > previous + 0.5) {
    const golfer = box.querySelector('.golfer');
    golfer.classList.remove('swing');
    void golfer.getBoundingClientRect(); // restart the CSS animation
    golfer.classList.add('swing');
  }
  box.querySelector('.golf').classList.toggle('holed', done);
  box.querySelector('.golf-minutes').textContent = `Today: ${formatMinutes(Math.floor(minutes))} of ${formatMinutes(goal)}`;
  box.querySelector('.golf-left').textContent = done
    ? ' – great work, the ball is in!'
    : ` – ${formatMinutes(Math.ceil(goal - minutes))} to go`;
  box.querySelector('.golf-bar div').style.width = Math.round(progress * 100) + '%';
}

/** HTML for the golf card, with a form to change the daily goal. */
function golfCard(goal) {
  return `<div class="card golf-card"><div class="golf-head"><h3>Today's putt</h3>
      <div class="golf-goal"><label for="goalMinutes">Daily goal (minutes)</label>
        <input id="goalMinutes" type="number" min="1" max="720" step="1" value="${goal}">
        <button class="secondary" id="saveGoal">Set goal</button></div></div>
    <p class="muted">Every minute you study with the focus timer rolls the ball closer. Reach your daily goal to sink the putt.</p>
    <div id="golfBox">${golfMarkup()}</div><div id="goalMsg"></div></div>`;
}

/** Connects the goal form; onSaved(goal) is called after the new goal is stored. */
function wireGoalForm(onSaved) {
  on('saveGoal', async () => {
    const minutes = parseInt(val('goalMinutes'), 10) || 0;
    const r = await api('study/goal', { minutes });
    banner('goalMsg', 'success', r.message);
    onSaved(minutes);
  }, 'goalMsg');
}
