// STATE VARIABLES
let currentUser = { authenticated: false };
let competitions = [];
let selectedCompetitionId = null;

// DOM ELEMENTS
const authBtn = document.getElementById('auth-btn');
const authModal = document.getElementById('auth-modal');
const closeModalBtn = document.querySelector('.close-modal-btn');
const btnShowLogin = document.getElementById('btn-show-login');
const btnShowRegister = document.getElementById('btn-show-register');
const loginForm = document.getElementById('login-form');
const registerAthleteForm = document.getElementById('register-athlete-form');
const userRoleText = document.getElementById('user-role-text');
const userBadge = document.getElementById('user-badge');

const navTabs = document.querySelectorAll('.nav-tab');
const tabContents = document.querySelectorAll('.tab-content');

const athleteNavBtn = document.getElementById('athlete-nav-btn');
const adminNavBtn = document.getElementById('admin-nav-btn');

// ON LOAD
document.addEventListener('DOMContentLoaded', () => {
    initTabs();
    checkAuth();
    loadPublicData();
    setupEventListeners();
});

// TAB SYSTEM
function initTabs() {
    navTabs.forEach(tab => {
        tab.addEventListener('click', () => {
            navTabs.forEach(t => t.classList.remove('active'));
            tabContents.forEach(c => c.classList.remove('active'));

            tab.classList.add('active');
            const activeTabId = tab.getAttribute('data-tab');
            document.getElementById(activeTabId).classList.add('active');

            // Tab-specific loads
            if (activeTabId === 'rankings-tab') {
                loadPublicCompetitions();
            } else if (activeTabId === 'medals-tab') {
                loadMedalStandings();
            } else if (activeTabId === 'stats-tab') {
                loadStatistics();
            } else if (activeTabId === 'athlete-tab') {
                loadAthletePortal();
            } else if (activeTabId === 'admin-tab') {
                loadAdminPortal();
            }
        });
    });
}

// AUTH FUNCTIONS
async function checkAuth() {
    try {
        const res = await fetch('/api/auth/user');
        currentUser = await res.json();
        updateUIForAuth();
    } catch (err) {
        console.error('Error checking auth', err);
        currentUser = { authenticated: false };
        updateUIForAuth();
    }
}

function updateUIForAuth() {
    if (currentUser.authenticated) {
        authBtn.textContent = 'Изход';
        
        // Update user badge
        userBadge.className = 'badge';
        if (currentUser.role === 'ROLE_ADMIN') {
            userBadge.classList.add('admin-badge');
            userRoleText.textContent = `Администратор (${currentUser.username})`;
            adminNavBtn.classList.remove('hidden');
            athleteNavBtn.classList.add('hidden');
        } else {
            userBadge.classList.add('athlete-badge');
            userRoleText.textContent = `Спортист: ${currentUser.athleteName || currentUser.username}`;
            athleteNavBtn.classList.remove('hidden');
            adminNavBtn.classList.add('hidden');
        }
    } else {
        authBtn.textContent = 'Вход';
        userBadge.className = 'badge public-badge';
        userRoleText.textContent = 'Публичен достъп';
        athleteNavBtn.classList.add('hidden');
        adminNavBtn.classList.add('hidden');
        
        // If we were on private tabs, go back to public tab
        const activeTab = document.querySelector('.nav-tab.active');
        if (activeTab && (activeTab.id === 'athlete-nav-btn' || activeTab.id === 'admin-nav-btn')) {
            document.querySelector('[data-tab="rankings-tab"]').click();
        }
    }
}

function setupEventListeners() {
    // Modal toggle
    authBtn.addEventListener('click', () => {
        if (currentUser.authenticated) {
            handleLogout();
        } else {
            authModal.style.display = 'flex';
        }
    });

    closeModalBtn.addEventListener('click', () => {
        authModal.style.display = 'none';
    });

    window.addEventListener('click', (e) => {
        if (e.target === authModal) {
            authModal.style.display = 'none';
        }
    });

    // Modal tabs toggle
    btnShowLogin.addEventListener('click', () => {
        btnShowLogin.classList.add('active');
        btnShowRegister.classList.remove('active');
        loginForm.classList.add('active');
        registerAthleteForm.classList.remove('active');
    });

    btnShowRegister.addEventListener('click', () => {
        btnShowRegister.classList.add('active');
        btnShowLogin.classList.remove('active');
        registerAthleteForm.classList.add('active');
        loginForm.classList.remove('active');
    });

    // Handle forms
    loginForm.addEventListener('submit', handleLogin);
    registerAthleteForm.addEventListener('submit', handleRegisterAthlete);
    
    // Athlete Profile Save & Delete
    document.getElementById('athlete-profile-form').addEventListener('submit', handleSaveProfile);
    document.getElementById('delete-profile-btn').addEventListener('click', handleDeleteProfile);

    // Admin Create Competition
    document.getElementById('create-competition-form').addEventListener('submit', handleCreateCompetition);
}

async function handleLogin(e) {
    e.preventDefault();
    const username = document.getElementById('login-username').value;
    const password = document.getElementById('login-password').value;

    const bodyParams = new URLSearchParams();
    bodyParams.append('username', username);
    bodyParams.append('password', password);

    try {
        const res = await fetch('/api/auth/login', {
            method: 'POST',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
            body: bodyParams
        });

        if (res.ok) {
            authModal.style.display = 'none';
            loginForm.reset();
            await checkAuth();
            
            // Redirect depending on role
            if (currentUser.role === 'ROLE_ADMIN') {
                adminNavBtn.click();
            } else {
                athleteNavBtn.click();
            }
        } else {
            const errData = await res.json();
            alert('Грешка при вход: ' + (errData.message || 'Невалидни данни.'));
        }
    } catch (err) {
        alert('Грешка при комуникация със сървъра.');
    }
}

async function handleRegisterAthlete(e) {
    e.preventDefault();
    const name = document.getElementById('reg-name').value;
    const country = document.getElementById('reg-country').value;
    const gender = document.getElementById('reg-gender').value;
    const dob = document.getElementById('reg-dob').value;
    const username = document.getElementById('reg-username').value;
    const password = document.getElementById('reg-password').value;

    if (!dob) {
        alert('Моля, въведете дата на раждане.');
        return;
    }

    const dobDate = new Date(dob);
    const today = new Date();
    if (dobDate > today) {
        alert('Датата на раждане трябва да бъде в миналото.');
        return;
    }

    const payload = { name, country, gender, dateOfBirth: dob };

    try {
        const res = await fetch(`/api/athletes?username=${encodeURIComponent(username)}&password=${encodeURIComponent(password)}`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });

        if (res.ok) {
            alert('Регистрацията е успешна! Сега влезте с профила си.');
            registerAthleteForm.reset();
            btnShowLogin.click();
        } else {
            const errors = await res.json();
            const errMsg = errors.error || Object.values(errors).join(', ');
            alert('Грешка при регистрация: ' + errMsg);
        }
    } catch (err) {
        alert('Грешка при свързване със сървъра.');
    }
}

async function handleLogout() {
    try {
        const res = await fetch('/api/auth/logout', { method: 'POST' });
        if (res.ok) {
            currentUser = { authenticated: false };
            updateUIForAuth();
            loadPublicData();
        }
    } catch (err) {
        console.error('Logout error', err);
    }
}

// PUBLIC TAB: RANKINGS & RESULTS
function loadPublicData() {
    loadPublicCompetitions();
    loadMedalStandings();
    loadStatistics();
}

async function loadPublicCompetitions() {
    try {
        const res = await fetch('/api/public/competitions');
        competitions = await res.json();
        renderPublicCompetitionsList();
    } catch (err) {
        console.error('Error loading competitions', err);
    }
}

function renderPublicCompetitionsList() {
    const listContainer = document.getElementById('public-competitions-list');
    listContainer.innerHTML = '';

    if (competitions.length === 0) {
        listContainer.innerHTML = '<p class="desc-text">Няма въведени състезания.</p>';
        return;
    }

    competitions.forEach(c => {
        const item = document.createElement('div');
        item.className = `list-card-item ${selectedCompetitionId === c.id ? 'active' : ''}`;
        
        let statusText = 'Предстоящо';
        let statusClass = 'status-created';
        if (c.status === 'RUN1_DONE') {
            statusText = 'Манш 1 приключил';
            statusClass = 'status-run1done';
        } else if (c.status === 'COMPLETED') {
            statusText = 'Приключило';
            statusClass = 'status-completed';
        }

        const formattedDate = new Date(c.date).toLocaleDateString('bg-BG');

        item.innerHTML = `
            <div class="list-card-header">
                <span class="list-card-title">${c.name}</span>
                <span class="list-card-type ${c.type === 'SLALOM' ? 'type-slalom' : 'type-biathlon'}">
                    ${c.type === 'SLALOM' ? 'Ски слалом' : 'Биатлон'}
                </span>
            </div>
            <div class="list-card-meta">
                <span>Категория: ${c.gender === 'MALE' ? 'Мъже' : 'Жени'} (възраст ${c.minAge}+)</span>
                <span>Дата: ${formattedDate}</span>
            </div>
            <div style="margin-top: 4px;">
                <span class="status-badge ${statusClass}">${statusText}</span>
            </div>
        `;

        item.addEventListener('click', () => {
            selectedCompetitionId = c.id;
            renderPublicCompetitionsList(); // update active state visual
            loadCompetitionResults(c.id);
        });

        listContainer.appendChild(item);
    });
}

async function loadCompetitionResults(compId) {
    const panel = document.getElementById('public-results-panel');
    panel.innerHTML = '<p class="desc-text">Зареждане на резултати...</p>';

    try {
        const res = await fetch(`/api/public/competitions/${compId}/results`);
        const data = await res.json();
        renderResultsPanel(data);
    } catch (err) {
        panel.innerHTML = '<p class="desc-text">Грешка при зареждане на резултатите.</p>';
    }
}

function renderResultsPanel(data) {
    const panel = document.getElementById('public-results-panel');
    panel.innerHTML = '';

    const comp = data.competition;
    const results = data.results.filter(r => r.approved);

    const formattedDate = new Date(comp.date).toLocaleDateString('bg-BG');

    const headerHtml = `
        <div style="display:flex; justify-content:space-between; align-items:center; border-bottom:1px solid var(--border-color); padding-bottom:12px;">
            <div>
                <h3 style="margin-bottom:4px;">${comp.name}</h3>
                <span class="status-badge ${comp.status === 'COMPLETED' ? 'status-completed' : comp.status === 'RUN1_DONE' ? 'status-run1done' : 'status-created'}">
                    ${comp.status === 'COMPLETED' ? 'Приключило' : comp.status === 'RUN1_DONE' ? 'Манш 1 приключил' : 'Предстоящо'}
                </span>
            </div>
            <div style="text-align:right; font-size:0.85rem; color:var(--text-muted);">
                <div>Вид: ${comp.type === 'SLALOM' ? 'Ски слалом' : 'Биатлон'}</div>
                <div>Категория: ${comp.gender === 'MALE' ? 'Мъже' : 'Жени'} (${comp.minAge}+ г.)</div>
                <div>Дата: ${formattedDate}</div>
            </div>
        </div>
    `;

    if (results.length === 0) {
        panel.innerHTML = headerHtml + `
            <div class="empty-state" style="padding: 40px 0;">
                <span class="empty-icon">👥</span>
                <h3>Няма записани състезатели</h3>
                <p>Няма регистрирани спортисти за тази дисциплина.</p>
            </div>
        `;
        return;
    }

    let resultsTableHtml = '';
    if (comp.type === 'SLALOM') {
        resultsTableHtml = `
            <div class="table-responsive" style="margin-top:16px;">
                <table class="data-table">
                    <thead>
                        <tr>
                            <th>Място</th>
                            <th>Спортист</th>
                            <th>Държава</th>
                            <th>Манш 1</th>
                            <th>Манш 2</th>
                            <th>Крайно време</th>
                            <th>Медал</th>
                        </tr>
                    </thead>
                    <tbody>
                        ${results.map(r => {
                            const isRanked = r.finalRank !== null;
                            const medalIcon = getMedalIcon(r.medal);
                            
                            return `
                                <tr class="${isRanked && r.finalRank <= 3 ? 'highlighted' : ''}">
                                    <td>${isRanked ? `<strong>${r.finalRank}</strong>` : '-'}</td>
                                    <td>${r.athlete.name}</td>
                                    <td>${r.athlete.country}</td>
                                    <td>${formatTime(r.run1Time, r.run1Status)}</td>
                                    <td>${r.run2Qualified ? formatTime(r.run2Time, r.run2Status) : '<span style="color:var(--text-muted); font-size:0.8rem;">Не се класира</span>'}</td>
                                    <td>${isRanked ? `<strong>${r.totalTime.toFixed(3)} сек.</strong>` : '-'}</td>
                                    <td class="medal-cell">${medalIcon}</td>
                                </tr>
                            `;
                        }).join('')}
                    </tbody>
                </table>
            </div>
        `;
    } else {
        // Biathlon
        resultsTableHtml = `
            <div class="table-responsive" style="margin-top:16px;">
                <table class="data-table">
                    <thead>
                        <tr>
                            <th>Място</th>
                            <th>Спортист</th>
                            <th>Държава</th>
                            <th>Време бягане</th>
                            <th>Пропуски</th>
                            <th>Наказание (+1м/пр)</th>
                            <th>Крайно време</th>
                            <th>Медал</th>
                        </tr>
                    </thead>
                    <tbody>
                        ${results.map(r => {
                            const isRanked = r.finalRank !== null;
                            const medalIcon = getMedalIcon(r.medal);
                            const penaltyFormatted = r.penaltyTime !== null ? `${(r.penaltyTime / 60).toFixed(0)} мин.` : '-';
                            
                            return `
                                <tr class="${isRanked && r.finalRank <= 3 ? 'highlighted' : ''}">
                                    <td>${isRanked ? `<strong>${r.finalRank}</strong>` : '-'}</td>
                                    <td>${r.athlete.name}</td>
                                    <td>${r.athlete.country}</td>
                                    <td>${r.skiTime !== null ? `${r.skiTime.toFixed(3)} сек.` : '-'}</td>
                                    <td>${r.misses !== null ? r.misses : '-'}</td>
                                    <td>${penaltyFormatted}</td>
                                    <td>${isRanked ? `<strong>${r.finalTime.toFixed(3)} сек.</strong>` : '-'}</td>
                                    <td class="medal-cell">${medalIcon}</td>
                                </tr>
                            `;
                        }).join('')}
                    </tbody>
                </table>
            </div>
        `;
    }

    panel.innerHTML = headerHtml + resultsTableHtml;
}

// TAB 2: MEDAL STANDINGS
async function loadMedalStandings() {
    try {
        const res = await fetch('/api/public/standings');
        const standings = await res.json();
        renderMedalsTable(standings);
    } catch (err) {
        console.error('Error loading standings', err);
    }
}

function renderMedalsTable(standings) {
    const tbody = document.querySelector('#medals-table tbody');
    tbody.innerHTML = '';

    if (standings.length === 0) {
        tbody.innerHTML = '<tr><td colspan="5" style="text-align:center;" class="desc-text">Няма раздадени медали все още.</td></tr>';
        return;
    }

    standings.forEach(s => {
        const tr = document.createElement('tr');
        tr.innerHTML = `
            <td><strong>${s.country}</strong></td>
            <td class="medal-cell medal-gold">🥇 ${s.gold}</td>
            <td class="medal-cell medal-silver">🥈 ${s.silver}</td>
            <td class="medal-cell medal-bronze">🥉 ${s.bronze}</td>
            <td><strong>${s.total}</strong></td>
        `;
        tbody.appendChild(tr);
    });
}

// TAB 3: OLYMPIC STATISTICS
async function loadStatistics() {
    try {
        const res = await fetch('/api/public/statistics');
        const stats = await res.json();

        document.getElementById('stat-avg-age').textContent = `${stats.averageAge.toFixed(1)} г.`;
        document.getElementById('stat-total-athletes').textContent = stats.totalAthletes;
        document.getElementById('stat-total-competitions').textContent = stats.totalCompetitions;

        renderMedalistHighlight('youngest-medalist-card', stats.youngestMedalist);
        renderMedalistHighlight('oldest-medalist-card', stats.oldestMedalist);
    } catch (err) {
        console.error('Error loading stats', err);
    }
}

function renderMedalistHighlight(containerId, athlete) {
    const container = document.getElementById(containerId);
    if (!athlete) {
        container.innerHTML = '<p class="desc-text" style="margin:0;">Няма определен медалист.</p>';
        return;
    }

    const birthDate = new Date(athlete.dateOfBirth);
    const age = new Date().getFullYear() - birthDate.getFullYear();

    container.innerHTML = `
        <div class="medalist-name">🎖️ ${athlete.name}</div>
        <div class="medalist-country">Държава: ${athlete.country}</div>
        <div class="medalist-age">Възраст: ${age} г. (Р. ${birthDate.toLocaleDateString('bg-BG')})</div>
    `;
}

// TAB 4: ATHLETE PORTAL
async function loadAthletePortal() {
    try {
        // 1. Fetch own profile data
        const res = await fetch('/api/athletes/me');
        if (!res.ok) {
            alert('Грешка при зареждане на профила.');
            return;
        }
        const profile = await res.json();
        
        document.getElementById('profile-name').value = profile.name;
        document.getElementById('profile-country').value = profile.country;
        document.getElementById('profile-gender').value = profile.gender;
        document.getElementById('profile-dob').value = profile.dateOfBirth;

        // 2. Fetch all competitions and filter which are open for registration
        const compRes = await fetch('/api/public/competitions');
        const allComps = await compRes.json();

        // Fetch already registered comps
        const availableList = document.getElementById('athlete-available-competitions');
        availableList.innerHTML = '';

        const openComps = allComps.filter(c => c.status === 'CREATED' && c.gender === profile.gender);

        if (openComps.length === 0) {
            availableList.innerHTML = '<li>Няма налични състезания за записване.</li>';
            return;
        }

        // Check if athlete is registered in them
        for (const comp of openComps) {
            const regRes = await fetch(`/api/public/competitions/${comp.id}/registrations`);
            const registrations = await regRes.json();
            const myReg = registrations.find(r => r.athlete.id === profile.id);
            const isRegistered = !!myReg;
            const isApproved = myReg ? myReg.approved : false;

            // Compute age
            const compDate = new Date(comp.date);
            const birthDate = new Date(profile.dateOfBirth);
            let ageAtComp = compDate.getFullYear() - birthDate.getFullYear();
            const m = compDate.getMonth() - birthDate.getMonth();
            if (m < 0 || (m === 0 && compDate.getDate() < birthDate.getDate())) {
                ageAtComp--;
            }

            const li = document.createElement('li');
            
            let actionBtnHtml = '';
            if (isRegistered) {
                if (isApproved) {
                    actionBtnHtml = '<span class="status-badge status-completed">Записан</span>';
                } else {
                    actionBtnHtml = '<span class="status-badge status-run1done" style="background-color: var(--warning); color: black; font-weight: 600;">Чака одобрение</span>';
                }
            } else if (ageAtComp < comp.minAge) {
                actionBtnHtml = `<span style="color:var(--danger); font-size:0.8rem; font-weight:600;">Недопустима възраст (мин. ${comp.minAge} г., вие сте на ${ageAtComp} г.)</span>`;
            } else {
                actionBtnHtml = `<button class="btn btn-primary btn-sm" onclick="registerForComp(${profile.id}, ${comp.id})">Запиши ме</button>`;
            }

            const formattedDate = new Date(comp.date).toLocaleDateString('bg-BG');

            li.innerHTML = `
                <div>
                    <strong>${comp.name}</strong>
                    <div style="font-size:0.8rem; color:var(--text-muted); margin-top:2px;">
                        Вид: ${comp.type === 'SLALOM' ? 'Слалом' : 'Биатлон'} | Дата: ${formattedDate}
                    </div>
                </div>
                <div>${actionBtnHtml}</div>
            `;
            availableList.appendChild(li);
        }
    } catch (err) {
        console.error('Error loading athlete portal', err);
    }
}

async function registerForComp(athleteId, competitionId) {
    try {
        const res = await fetch('/api/registrations', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ athleteId, competitionId })
        });

        if (res.ok) {
            alert('Успешна регистрация за състезанието!');
            loadAthletePortal();
        } else {
            const errMsg = await res.text();
            alert('Грешка при записване: ' + errMsg);
        }
    } catch (err) {
        alert('Грешка при връзка със сървъра.');
    }
}

async function handleSaveProfile(e) {
    e.preventDefault();
    const name = document.getElementById('profile-name').value;
    const country = document.getElementById('profile-country').value;
    const gender = document.getElementById('profile-gender').value;
    const dob = document.getElementById('profile-dob').value;

    const payload = { name, country, gender, dateOfBirth: dob };

    try {
        const res = await fetch('/api/athletes/me', {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });

        if (res.ok) {
            alert('Профилът е обновен успешно!');
            checkAuth();
            loadAthletePortal();
        } else {
            const errs = await res.json();
            alert('Грешка при записване: ' + JSON.stringify(errs));
        }
    } catch (err) {
        alert('Грешка при записване на промените.');
    }
}

async function handleDeleteProfile() {
    if (!confirm('Сигурни ли сте, че искате да изтриете своя профил и акаунт? Това действие е необратимо и ще изтрие всички ваши регистрации и класирания.')) {
        return;
    }

    try {
        const res = await fetch('/api/athletes/me', { method: 'DELETE' });
        if (res.ok) {
            alert('Вашият профил и акаунт бяха успешно изтрити.');
            currentUser = { authenticated: false };
            updateUIForAuth();
            loadPublicData();
        } else {
            alert('Грешка при изтриване на профила.');
        }
    } catch (err) {
        alert('Грешка при връзка със сървъра.');
    }
}

// TAB 5: ADMIN PORTAL
async function loadAdminPortal() {
    try {
        const res = await fetch('/api/competitions');
        const comps = await res.json();
        renderAdminCompetitionsList(comps);
        document.getElementById('admin-result-entry-panel').classList.add('hidden');
    } catch (err) {
        console.error('Error loading admin portal', err);
    }
}

function renderAdminCompetitionsList(comps) {
    const list = document.getElementById('admin-competitions-list');
    list.innerHTML = '';

    if (comps.length === 0) {
        list.innerHTML = '<li>Няма състезания за управление.</li>';
        return;
    }

    comps.forEach(c => {
        const li = document.createElement('li');
        
        let statusText = 'Предстоящо';
        let statusClass = 'status-created';
        let actionBtnText = 'Въвеждане на резултати';
        
        if (c.status === 'RUN1_DONE') {
            statusText = 'Манш 1 приключен';
            statusClass = 'status-run1done';
            actionBtnText = 'Въвеждане на Манш 2';
        } else if (c.status === 'COMPLETED') {
            statusText = 'Приключено';
            statusClass = 'status-completed';
            actionBtnText = 'Виж резултати';
        }

        li.innerHTML = `
            <div>
                <strong>${c.name}</strong> 
                <span class="status-badge ${statusClass}" style="margin-left:8px;">${statusText}</span>
                <div style="font-size:0.8rem; color:var(--text-muted); margin-top:2px;">
                    ${c.type === 'SLALOM' ? 'Ски слалом' : 'Биатлон'} | Кат: ${c.gender === 'MALE' ? 'Мъже' : 'Жени'}
                </div>
            </div>
            <div class="form-actions" style="margin-top:0;">
                <button class="btn btn-secondary btn-sm" onclick="showAdminResultEntryPanel(${c.id})">${actionBtnText}</button>
                <button class="btn btn-danger btn-sm" style="padding:6px 12px;" onclick="deleteCompetition(${c.id})">🗑️</button>
            </div>
        `;
        list.appendChild(li);
    });
}

async function handleCreateCompetition(e) {
    e.preventDefault();
    const name = document.getElementById('comp-name').value;
    const type = document.getElementById('comp-type').value;
    const gender = document.getElementById('comp-gender').value;
    const minAge = document.getElementById('comp-minage').value;
    const date = document.getElementById('comp-date').value;

    const payload = { name, type, gender, minAge, date };

    try {
        const res = await fetch('/api/competitions', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });

        if (res.ok) {
            alert('Състезанието беше успешно създадено!');
            document.getElementById('create-competition-form').reset();
            loadAdminPortal();
            loadPublicCompetitions();
        } else {
            const errs = await res.json();
            alert('Грешка при създаване: ' + JSON.stringify(errs));
        }
    } catch (err) {
        alert('Грешка при комуникация със сървъра.');
    }
}

async function deleteCompetition(compId) {
    if (!confirm('Сигурни ли сте, че искате да изтриете това състезание? Всички свързани с него резултати ще бъдат изтрити.')) {
        return;
    }

    try {
        const res = await fetch(`/api/competitions/${compId}`, { method: 'DELETE' });
        if (res.ok) {
            alert('Състезанието бе успешно изтрито.');
            loadAdminPortal();
            loadPublicCompetitions();
        }
    } catch (err) {
        alert('Грешка при изтриване.');
    }
}

// ADMIN RESULTS ENTRY AND PROCESSING
async function showAdminResultEntryPanel(compId) {
    const entryPanel = document.getElementById('admin-result-entry-panel');
    entryPanel.classList.remove('hidden');
    entryPanel.innerHTML = '<p class="desc-text">Зареждане на данни за въвеждане...</p>';

    try {
        const res = await fetch(`/api/public/competitions/${compId}/results`);
        const data = await res.json();
        
        const comp = data.competition;
        const results = data.results;

        const approvedParticipants = results.filter(r => r.approved);
        const pendingParticipants = results.filter(r => !r.approved);

        let html = `
            <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:18px;">
                <h3>Управление на резултати: ${comp.name}</h3>
                <button class="btn btn-secondary btn-sm" onclick="document.getElementById('admin-result-entry-panel').classList.add('hidden')">Затвори</button>
            </div>
        `;

        if (comp.status === 'CREATED') {
            // Participant management section
            html += `
                <div class="participant-management-section card" style="margin-top: 15px; margin-bottom: 25px; padding: 15px; border: 1px solid var(--border-color); background: rgba(255, 255, 255, 0.02);">
                    <h4 style="margin-bottom: 12px; display:flex; align-items:center; gap:8px;">🏃 Управление на участници</h4>
                    <div style="display: flex; gap: 20px; flex-wrap: wrap;">
                        <!-- List of current participants (Approved and Pending) -->
                        <div style="flex: 1.2; min-width: 250px;">
                            <h5 style="color: var(--text-muted); font-size: 0.9rem; margin-bottom: 8px;">Одобрени състезатели (${approvedParticipants.length})</h5>
                            ${approvedParticipants.length === 0 ? '<p style="font-size:0.85rem; color:var(--text-muted);">Няма одобрени състезатели.</p>' : `
                                <ul id="admin-participants-list" class="clean-list" style="max-height: 150px; overflow-y: auto; border: 1px solid var(--border-color); border-radius: 6px; padding: 5px; margin-bottom: 15px;">
                                    ${approvedParticipants.map(r => `
                                        <li style="display:flex; justify-content:space-between; align-items:center; padding: 6px 10px; border-bottom: 1px solid rgba(255,255,255,0.03);">
                                            <span style="font-size:0.9rem; font-weight:500;">${r.athlete.name} (${r.athlete.country})</span>
                                            <button class="btn btn-danger btn-sm" style="padding: 2px 6px; font-size: 0.8rem;" onclick="unregisterAthleteAdmin(${r.athlete.id}, ${comp.id})">🗑️</button>
                                        </li>
                                    `).join('')}
                                </ul>
                            `}

                            <h5 style="color: var(--text-muted); font-size: 0.9rem; margin-bottom: 8px;">Чакащи одобрение (${pendingParticipants.length})</h5>
                            ${pendingParticipants.length === 0 ? '<p style="font-size:0.85rem; color:var(--text-muted);">Няма чакащи състезатели.</p>' : `
                                <ul id="admin-pending-participants-list" class="clean-list" style="max-height: 150px; overflow-y: auto; border: 1px solid var(--border-color); border-radius: 6px; padding: 5px;">
                                    ${pendingParticipants.map(r => `
                                        <li style="display:flex; justify-content:space-between; align-items:center; padding: 6px 10px; border-bottom: 1px solid rgba(255,255,255,0.03);">
                                            <span style="font-size:0.9rem; font-weight:500;">${r.athlete.name} (${r.athlete.country})</span>
                                            <div style="display:flex; gap:4px;">
                                                <button class="btn btn-success btn-sm" style="padding: 2px 6px; font-size: 0.8rem;" onclick="approveAthleteAdmin(${r.athlete.id}, ${comp.id})">✅ Одобри</button>
                                                <button class="btn btn-danger btn-sm" style="padding: 2px 6px; font-size: 0.8rem;" onclick="unregisterAthleteAdmin(${r.athlete.id}, ${comp.id})">❌ Откажи</button>
                                            </div>
                                        </li>
                                    `).join('')}
                                </ul>
                            `}
                        </div>
                        <!-- Add new participant -->
                        <div style="flex: 0.8; min-width: 250px; display:flex; flex-direction:column; justify-content: flex-start;">
                            <h5 style="color: var(--text-muted); font-size: 0.9rem; margin-bottom: 8px;">Записване на състезател</h5>
                            <div class="form-group" style="display: flex; gap: 8px; margin-bottom: 0;">
                                <select id="admin-add-participant-select" class="form-control" style="flex: 1; background: var(--bg-dark); color: var(--text-main); border: 1px solid var(--border-color); border-radius: 4px; padding: 6px 12px; font-size: 0.9rem;">
                                    <option value="">Зареждане на състезатели...</option>
                                </select>
                                <button type="button" class="btn btn-success btn-sm" style="white-space: nowrap;" id="admin-add-participant-btn">Запиши</button>
                            </div>
                        </div>
                    </div>
                </div>
            `;
        }

        if (approvedParticipants.length === 0) {
            html += '<p class="desc-text" style="color:var(--warning); font-weight:500; margin-top:15px;">Въвеждането на резултати ще бъде достъпно след като одобрите поне един състезател.</p>';
            entryPanel.innerHTML = html;
            
            if (comp.status === 'CREATED') {
                loadEligibleAthletesForDropdown(comp, results);
            }
            return;
        }

        if (comp.type === 'SLALOM') {
            if (comp.status === 'CREATED') {
                // Show Slalom Run 1 entry form
                html += `
                    <p class="desc-text">Въведете времената и статуса на участниците в <strong>Първи манш</strong>. 
                    При записване системата автоматично ще определи първите 30 за Втори манш.</p>
                    <form id="admin-slalom-run1-form" class="app-form">
                        <table class="results-entry-table">
                            <thead>
                                <tr>
                                    <th>Спортист</th>
                                    <th>Държава</th>
                                    <th>Статус Run 1</th>
                                    <th>Време Run 1 (сек.)</th>
                                </tr>
                            </thead>
                            <tbody>
                                ${approvedParticipants.map(r => `
                                    <tr>
                                        <td><strong>${r.athlete.name}</strong></td>
                                        <td>${r.athlete.country}</td>
                                        <td>
                                            <select class="run1-status-select" data-athlete-id="${r.athlete.id}">
                                                <option value="FINISHED" ${r.run1Status === 'FINISHED' ? 'selected' : ''}>Завършил (FINISHED)</option>
                                                <option value="DNF" ${r.run1Status === 'DNF' ? 'selected' : ''}>Не завършил (DNF)</option>
                                                <option value="DNS" ${r.run1Status === 'DNS' ? 'selected' : ''}>Не стартирал (DNS)</option>
                                            </select>
                                        </td>
                                        <td>
                                            <input type="number" step="0.001" min="0" class="run1-time-input" data-athlete-id="${r.athlete.id}" value="${r.run1Time !== null && r.run1Time !== undefined ? r.run1Time : 50.000}" required>
                                        </td>
                                    </tr>
                                `).join('')}
                            </tbody>
                        </table>
                        <button type="submit" class="btn btn-success">Запази Рунд 1 и определи класирани за Рунд 2</button>
                    </form>
                `;
            } else if (comp.status === 'RUN1_DONE') {
                // Show Slalom Run 2 start order & times entry
                // Run 2 start order is reverse of Run 1 times
                const startListRes = await fetch(`/api/results/slalom/${comp.id}/run2-startlist`);
                const startList = await startListRes.json();

                html += `
                    <div style="margin-bottom:15px; border-bottom:1px solid var(--border-color); padding-bottom:15px; display:flex; gap:10px;">
                        <button type="button" class="btn btn-secondary btn-sm" onclick="showAdminSlalomEditForm(${comp.id}, 1)">✏️ Редактирай Манш 1</button>
                        <button type="button" class="btn btn-danger btn-sm" onclick="resetCompetitionAdmin(${comp.id})">🔄 Нулирай резултатите</button>
                    </div>
                `;

                if (startList.length === 0) {
                    html += `
                        <p class="desc-text" style="color:var(--danger);">Нито един състезател не е завършил първия манш, така че няма квалифицирани за втория манш.</p>
                        <button class="btn btn-primary" onclick="completeCompetitionEmpty(${comp.id})">Приключи състезанието без победители</button>
                    `;
                } else {
                    html += `
                        <p class="desc-text"><strong>Стартов лист за Втори манш (Slowest-First)</strong>. 
                        Редът на спускане е определен автоматично според времената от първия манш.</p>
                        <form id="admin-slalom-run2-form" class="app-form">
                            <table class="results-entry-table">
                                <thead>
                                    <tr>
                                        <th>Стартов №</th>
                                        <th>Спортист</th>
                                        <th>Държава</th>
                                        <th>Време Манш 1</th>
                                        <th>Статус Run 2</th>
                                        <th>Време Run 2 (сек.)</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    ${startList.map((r, index) => `
                                        <tr>
                                            <td><strong>${index + 1}</strong></td>
                                            <td><strong>${r.athlete.name}</strong></td>
                                            <td>${r.athlete.country}</td>
                                            <td>${r.run1Time.toFixed(3)} сек.</td>
                                            <td>
                                                <select class="run2-status-select" data-athlete-id="${r.athlete.id}">
                                                    <option value="FINISHED" ${r.run2Status === 'FINISHED' ? 'selected' : ''}>Завършил (FINISHED)</option>
                                                    <option value="DNF" ${r.run2Status === 'DNF' ? 'selected' : ''}>Не завършил (DNF)</option>
                                                    <option value="DNS" ${r.run2Status === 'DNS' ? 'selected' : ''}>Не стартирал (DNS)</option>
                                                </select>
                                            </td>
                                            <td>
                                                <input type="number" step="0.001" min="0" class="run2-time-input" data-athlete-id="${r.athlete.id}" value="${r.run2Time !== null && r.run2Time !== undefined ? r.run2Time : 50.000}" required>
                                            </td>
                                        </tr>
                                    `).join('')}
                                </tbody>
                            </table>
                            <button type="submit" class="btn btn-success">Запази резултати и изчисли крайно класиране</button>
                        </form>
                    `;
                }
            } else if (comp.status === 'COMPLETED') {
                html += `
                    <div style="margin-bottom:15px; border-bottom:1px solid var(--border-color); padding-bottom:15px;">
                        <p class="desc-text" style="color:var(--success); font-weight:600; margin-bottom:10px;">Резултатите за това състезание са приключени и класирането е окончателно.</p>
                        <div style="display:flex; gap:10px;">
                            <button class="btn btn-secondary btn-sm" onclick="showAdminSlalomEditForm(${comp.id}, 1)">✏️ Редактирай Манш 1</button>
                            <button class="btn btn-secondary btn-sm" onclick="showAdminSlalomEditForm(${comp.id}, 2)">✏️ Редактирай Манш 2</button>
                            <button class="btn btn-danger btn-sm" onclick="resetCompetitionAdmin(${comp.id})">🔄 Нулирай резултатите</button>
                        </div>
                    </div>
                `;
            }
        } else {
            // BIATHLON
            if (comp.status === 'CREATED' || comp.status === 'COMPLETED') {
                if (comp.status === 'COMPLETED') {
                    html += `
                        <div style="margin-bottom:15px; border-bottom:1px solid var(--border-color); padding-bottom:15px; display:flex; gap:10px;">
                            <button type="button" class="btn btn-danger btn-sm" onclick="resetCompetitionAdmin(${comp.id})">🔄 Нулирай резултатите</button>
                        </div>
                    `;
                }
                html += `
                    <p class="desc-text">${comp.status === 'COMPLETED' ? '<strong>Редактиране на резултати</strong>. Променете времената и пропуските при нужда.' : 'Въведете основното ски време и брой пропуски при стрелбата. Всяка грешка при стрелба начислява наказателно време от +1 минута (+60 сек).'}</p>
                    <form id="admin-biathlon-form" class="app-form">
                        <table class="results-entry-table">
                            <thead>
                                <tr>
                                    <th>Спортист</th>
                                    <th>Държава</th>
                                    <th>Статус</th>
                                    <th>Ски-бягане време (сек)</th>
                                    <th>Брой пропуски</th>
                                </tr>
                            </thead>
                            <tbody>
                                ${approvedParticipants.map(r => `
                                    <tr>
                                        <td><strong>${r.athlete.name}</strong></td>
                                        <td>${r.athlete.country}</td>
                                        <td>
                                            <select class="biathlon-status-select" data-athlete-id="${r.athlete.id}">
                                                <option value="FINISHED" ${r.status === 'FINISHED' ? 'selected' : ''}>Завършил (FINISHED)</option>
                                                <option value="DNF" ${r.status === 'DNF' ? 'selected' : ''}>Не завършил (DNF)</option>
                                                <option value="DNS" ${r.status === 'DNS' ? 'selected' : ''}>Не стартирал (DNS)</option>
                                            </select>
                                        </td>
                                        <td>
                                            <input type="number" step="0.001" min="0" class="biathlon-time-input" data-athlete-id="${r.athlete.id}" value="${r.skiTime !== null && r.skiTime !== undefined ? r.skiTime : 1200.000}" required>
                                        </td>
                                        <td>
                                            <input type="number" min="0" max="20" class="biathlon-misses-input" data-athlete-id="${r.athlete.id}" value="${r.misses !== null && r.misses !== undefined ? r.misses : 0}" required>
                                        </td>
                                    </tr>
                                `).join('')}
                            </tbody>
                        </table>
                        <button type="submit" class="btn btn-success">${comp.status === 'COMPLETED' ? 'Запази промените' : 'Запази и изчисли класиране'}</button>
                    </form>
                `;
            }
        }

        entryPanel.innerHTML = html;

        // Populate dropdown if status is CREATED
        if (comp.status === 'CREATED') {
            loadEligibleAthletesForDropdown(comp, results);
        }

        // Attach dynamic form listeners
        const run1Form = document.getElementById('admin-slalom-run1-form');
        if (run1Form) {
            run1Form.addEventListener('submit', (e) => submitSlalomRun1(e, comp.id));
        }

        const run2Form = document.getElementById('admin-slalom-run2-form');
        if (run2Form) {
            run2Form.addEventListener('submit', (e) => submitSlalomRun2(e, comp.id));
        }

        const biathlonForm = document.getElementById('admin-biathlon-form');
        if (biathlonForm) {
            biathlonForm.addEventListener('submit', (e) => submitBiathlonResults(e, comp.id));
        }

    } catch (err) {
        console.error(err);
        entryPanel.innerHTML = '<p class="desc-text">Грешка при зареждане на данните за управление.</p>';
    }
}

async function submitSlalomRun1(e, compId) {
    e.preventDefault();
    const rows = document.querySelectorAll('.results-entry-table tbody tr');
    const inputs = [];

    rows.forEach(row => {
        const select = row.querySelector('.run1-status-select');
        const timeInput = row.querySelector('.run1-time-input');
        const athleteId = parseInt(select.getAttribute('data-athlete-id'));
        const status = select.value;
        const time = parseFloat(timeInput.value);

        inputs.push({ athleteId, run1Time: time, run1Status: status });
    });

    try {
        const res = await fetch(`/api/results/slalom/${compId}/run1`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(inputs)
        });

        if (res.ok) {
            alert('Резултатите от Манш 1 са запазени. Квалифицираните състезатели са определени!');
            loadAdminPortal();
            showAdminResultEntryPanel(compId);
            loadPublicCompetitions();
        } else {
            alert('Грешка при записване на резултатите.');
        }
    } catch (err) {
        alert('Грешка при комуникация.');
    }
}

async function submitSlalomRun2(e, compId) {
    e.preventDefault();
    const rows = document.querySelectorAll('.results-entry-table tbody tr');
    const inputs = [];

    rows.forEach(row => {
        const select = row.querySelector('.run2-status-select');
        const timeInput = row.querySelector('.run2-time-input');
        const athleteId = parseInt(select.getAttribute('data-athlete-id'));
        const status = select.value;
        const time = parseFloat(timeInput.value);

        inputs.push({ athleteId, run2Time: time, run2Status: status });
    });

    try {
        const res = await fetch(`/api/results/slalom/${compId}/run2`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(inputs)
        });

        if (res.ok) {
            alert('Състезанието е приключено успешно! Крайните класирания и медали са изчислени.');
            loadAdminPortal();
            loadPublicCompetitions();
            loadMedalStandings();
            loadStatistics();
        } else {
            alert('Грешка при записване на Рунд 2.');
        }
    } catch (err) {
        alert('Грешка при връзка със сървъра.');
    }
}

async function completeCompetitionEmpty(compId) {
    // Helper if nobody finishes run 1
    // We can just create a dummy put/post or delete, or we will just delete the competition and re-create it.
    alert('Тъй като никой не завърши манш 1, най-добре изтрийте състезанието и го създайте наново с нови участници.');
}

async function submitBiathlonResults(e, compId) {
    e.preventDefault();
    const rows = document.querySelectorAll('.results-entry-table tbody tr');
    const inputs = [];

    rows.forEach(row => {
        const select = row.querySelector('.biathlon-status-select');
        const timeInput = row.querySelector('.biathlon-time-input');
        const missesInput = row.querySelector('.biathlon-misses-input');
        
        const athleteId = parseInt(select.getAttribute('data-athlete-id'));
        const status = select.value;
        const skiTime = parseFloat(timeInput.value);
        const misses = parseInt(missesInput.value);

        inputs.push({ athleteId, skiTime, misses, status });
    });

    try {
        const res = await fetch(`/api/results/biathlon/${compId}`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(inputs)
        });

        if (res.ok) {
            alert('Резултатите са записани! Класирането и наказанията са изчислени.');
            loadAdminPortal();
            loadPublicCompetitions();
            loadMedalStandings();
            loadStatistics();
        } else {
            alert('Грешка при записване на резултати.');
        }
    } catch (err) {
        alert('Грешка при връзка със сървъра.');
    }
}

// FORMATTING HELPERS
function getMedalIcon(medal) {
    if (medal === 'GOLD') return '🥇';
    if (medal === 'SILVER') return '🥈';
    if (medal === 'BRONZE') return '🥉';
    return '';
}

function formatTime(time, status) {
    if (status === 'FINISHED') {
        return `${time.toFixed(3)} сек.`;
    }
    if (status === 'PENDING') {
        return '<span style="color:var(--text-muted);">Изчакване</span>';
    }
    return `<span style="color:var(--danger); font-weight:600;">${status}</span>`;
}

// ADMIN SLALOM EDIT FORM SHOW
async function showAdminSlalomEditForm(compId, run) {
    const entryPanel = document.getElementById('admin-result-entry-panel');
    entryPanel.innerHTML = '<p class="desc-text">Зареждане на форма за редакция...</p>';

    try {
        const res = await fetch(`/api/public/competitions/${compId}/results`);
        const data = await res.json();
        
        const comp = data.competition;
        const results = data.results;

        const approvedParticipants = results.filter(r => r.approved);

        let html = `
            <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:18px;">
                <h3>Редактиране на ${run === 1 ? 'Първи' : 'Втори'} манш: ${comp.name}</h3>
                <button class="btn btn-secondary btn-sm" onclick="showAdminResultEntryPanel(${compId})">Назад</button>
            </div>
        `;

        if (run === 1) {
            html += `
                <form id="admin-slalom-run1-form" class="app-form">
                    <table class="results-entry-table">
                        <thead>
                            <tr>
                                <th>Спортист</th>
                                <th>Държава</th>
                                <th>Статус Run 1</th>
                                <th>Време Run 1 (сек.)</th>
                            </tr>
                        </thead>
                        <tbody>
                            ${approvedParticipants.map(r => `
                                <tr>
                                    <td><strong>${r.athlete.name}</strong></td>
                                    <td>${r.athlete.country}</td>
                                    <td>
                                        <select class="run1-status-select" data-athlete-id="${r.athlete.id}">
                                            <option value="FINISHED" ${r.run1Status === 'FINISHED' ? 'selected' : ''}>Завършил (FINISHED)</option>
                                            <option value="DNF" ${r.run1Status === 'DNF' ? 'selected' : ''}>Не завършил (DNF)</option>
                                            <option value="DNS" ${r.run1Status === 'DNS' ? 'selected' : ''}>Не стартирал (DNS)</option>
                                        </select>
                                    </td>
                                    <td>
                                        <input type="number" step="0.001" min="0" class="run1-time-input" data-athlete-id="${r.athlete.id}" value="${r.run1Time !== null && r.run1Time !== undefined ? r.run1Time : 50.000}" required>
                                    </td>
                                </tr>
                            `).join('')}
                        </tbody>
                    </table>
                    <button type="submit" class="btn btn-success">Запази промените за Манш 1</button>
                </form>
            `;
        } else {
            const startList = results.filter(r => r.run2Qualified);
            
            if (startList.length === 0) {
                html += '<p class="desc-text" style="color:var(--danger);">Няма класирани състезатели за втория манш.</p>';
            } else {
                html += `
                    <form id="admin-slalom-run2-form" class="app-form">
                        <table class="results-entry-table">
                            <thead>
                                <tr>
                                    <th>Спортист</th>
                                    <th>Държава</th>
                                    <th>Време Манш 1</th>
                                    <th>Статус Run 2</th>
                                    <th>Време Run 2 (сек.)</th>
                                </tr>
                            </thead>
                            <tbody>
                                ${startList.map(r => `
                                    <tr>
                                        <td><strong>${r.athlete.name}</strong></td>
                                        <td>${r.athlete.country}</td>
                                        <td>${r.run1Time.toFixed(3)} сек.</td>
                                        <td>
                                            <select class="run2-status-select" data-athlete-id="${r.athlete.id}">
                                                <option value="FINISHED" ${r.run2Status === 'FINISHED' ? 'selected' : ''}>Завършил (FINISHED)</option>
                                                <option value="DNF" ${r.run2Status === 'DNF' ? 'selected' : ''}>Не завършил (DNF)</option>
                                                <option value="DNS" ${r.run2Status === 'DNS' ? 'selected' : ''}>Не стартирал (DNS)</option>
                                            </select>
                                        </td>
                                        <td>
                                            <input type="number" step="0.001" min="0" class="run2-time-input" data-athlete-id="${r.athlete.id}" value="${r.run2Time !== null && r.run2Time !== undefined ? r.run2Time : 50.000}" required>
                                        </td>
                                    </tr>
                                `).join('')}
                            </tbody>
                        </table>
                        <button type="submit" class="btn btn-success">Запази промените за Манш 2</button>
                    </form>
                `;
            }
        }

        entryPanel.innerHTML = html;

        const run1Form = document.getElementById('admin-slalom-run1-form');
        if (run1Form) {
            run1Form.addEventListener('submit', (e) => submitSlalomRun1(e, comp.id));
        }

        const run2Form = document.getElementById('admin-slalom-run2-form');
        if (run2Form) {
            run2Form.addEventListener('submit', (e) => submitSlalomRun2(e, comp.id));
        }
    } catch (err) {
        entryPanel.innerHTML = '<p class="desc-text">Грешка при зареждане на формата.</p>';
    }
}

// DROPDOWN LOAD ELIGIBLE ATHLETES FOR ADMIN
async function loadEligibleAthletesForDropdown(comp, results) {
    try {
        const athletesRes = await fetch('/api/athletes');
        const allAthletes = await athletesRes.json();
        
        const dropdown = document.getElementById('admin-add-participant-select');
        if (!dropdown) return;

        dropdown.innerHTML = '';
        
        const registeredIds = new Set(results.map(r => r.athlete.id));
        const compDate = new Date(comp.date);

        const eligible = allAthletes.filter(athlete => {
            if (registeredIds.has(athlete.id)) return false;
            if (athlete.gender !== comp.gender) return false;

            const birthDate = new Date(athlete.dateOfBirth);
            let ageAtComp = compDate.getFullYear() - birthDate.getFullYear();
            const m = compDate.getMonth() - birthDate.getMonth();
            if (m < 0 || (m === 0 && compDate.getDate() < birthDate.getDate())) {
                ageAtComp--;
            }
            return ageAtComp >= comp.minAge;
        });

        if (eligible.length === 0) {
            dropdown.innerHTML = '<option value="">Няма подходящи състезатели</option>';
            document.getElementById('admin-add-participant-btn').disabled = true;
        } else {
            dropdown.innerHTML = '<option value="">-- Изберете спортист --</option>';
            eligible.forEach(a => {
                dropdown.innerHTML += `<option value="${a.id}">${a.name} (${a.country})</option>`;
            });
            document.getElementById('admin-add-participant-btn').disabled = false;
        }

        const addBtn = document.getElementById('admin-add-participant-btn');
        if (addBtn) {
            const newAddBtn = addBtn.cloneNode(true);
            addBtn.parentNode.replaceChild(newAddBtn, addBtn);
            newAddBtn.addEventListener('click', () => registerAthleteAdmin(comp.id));
        }
    } catch (err) {
        console.error('Error fetching athletes for dropdown', err);
    }
}

// REGISTER ATHLETE VIA ADMIN
async function registerAthleteAdmin(compId) {
    const select = document.getElementById('admin-add-participant-select');
    const athleteId = select.value;
    if (!athleteId) {
        alert('Моля изберете състезател.');
        return;
    }

    try {
        const res = await fetch('/api/registrations', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ athleteId: parseInt(athleteId), competitionId: compId })
        });

        if (res.ok) {
            alert('Успешно записване на състезателя!');
            showAdminResultEntryPanel(compId);
        } else {
            const err = await res.text();
            alert('Грешка при записване: ' + err);
        }
    } catch (err) {
        alert('Грешка при комуникация със сървъра.');
    }
}

// UNREGISTER ATHLETE VIA ADMIN
async function unregisterAthleteAdmin(athleteId, compId) {
    if (!confirm('Сигурни ли сте, че искате да отпишете/откажете този състезател?')) {
        return;
    }

    try {
        const res = await fetch(`/api/competitions/${compId}/registrations/${athleteId}`, {
            method: 'DELETE'
        });

        if (res.ok) {
            alert('Операцията беше успешна.');
            showAdminResultEntryPanel(compId);
        } else {
            const err = await res.text();
            alert('Грешка: ' + err);
        }
    } catch (err) {
        alert('Грешка при комуникация.');
    }
}

// APPROVE ATHLETE REGISTRATION VIA ADMIN
async function approveAthleteAdmin(athleteId, compId) {
    try {
        const res = await fetch(`/api/competitions/${compId}/registrations/${athleteId}/approve`, {
            method: 'PUT'
        });

        if (res.ok) {
            alert('Успешно одобрен състезател!');
            showAdminResultEntryPanel(compId);
        } else {
            const err = await res.text();
            alert('Грешка при одобрение: ' + err);
        }
    } catch (err) {
        alert('Грешка при комуникация.');
    }
}

// RESET COMPETITION VIA ADMIN
async function resetCompetitionAdmin(compId) {
    if (!confirm('Сигурни ли сте, че искате да нулирате състезанието? Всички въведени времена, статуси и класирания ще бъдат изтрити, а състезанието ще се върне в етап "Предстоящо".')) {
        return;
    }

    try {
        const res = await fetch(`/api/competitions/${compId}/reset`, {
            method: 'POST'
        });

        if (res.ok) {
            alert('Състезанието беше успешно нулирано!');
            loadAdminPortal();
            showAdminResultEntryPanel(compId);
            loadPublicCompetitions();
        } else {
            alert('Грешка при нулиране.');
        }
    } catch (err) {
        alert('Грешка при комуникация.');
    }
}

