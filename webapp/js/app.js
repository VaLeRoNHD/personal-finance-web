let state = {
    accounts: [],
    categories: [],
    goals: [],
    transactions: []
};

document.addEventListener("DOMContentLoaded", async () => {
    document.getElementById("tx-date").value = new Date().toISOString().split("T")[0];

    // Проверка сессии
    const authRes = await fetch("api/auth");
    if (!authRes.ok) {
        window.location.href = "login.html";
        return;
    }
    const user = await authRes.json();
    document.getElementById("user-info").textContent = `${user.fullName} (${user.email})`;

    bindEvents();
    await reloadAll();
});

function bindEvents() {
    document.getElementById("logout-btn").addEventListener("click", async () => {
        await fetch("api/auth", {
            method: "POST",
            headers: { "Content-Type": "application/json; charset=UTF-8" },
            body: JSON.stringify({ action: "logout" })
        });
        window.location.href = "login.html";
    });

    document.getElementById("apply-filter-btn").addEventListener("click", reloadAll);
    document.getElementById("reset-filter-btn").addEventListener("click", () => {
        document.getElementById("filter-from").value = "";
        document.getElementById("filter-to").value = "";
        reloadAll();
    });

    document.getElementById("tx-type").addEventListener("change", updateCategorySelect);

    // Добавление счёта
    document.getElementById("account-form").addEventListener("submit", async (e) => {
        e.preventDefault();
        const body = {
            name: document.getElementById("acc-name").value,
            balance: document.getElementById("acc-balance").value || "0",
            currency: "RUB"
        };
        if (await apiPost("api/accounts", body, "Счёт создан")) {
            e.target.reset();
            document.getElementById("acc-balance").value = "0";
            await reloadAll();
        }
    });

    // Добавление операции
    document.getElementById("tx-form").addEventListener("submit", async (e) => {
        e.preventDefault();
        const body = {
            type: document.getElementById("tx-type").value,
            accountId: document.getElementById("tx-account").value,
            categoryId: document.getElementById("tx-category").value,
            amount: document.getElementById("tx-amount").value,
            transactionDate: document.getElementById("tx-date").value,
            comment: document.getElementById("tx-comment").value
        };
        if (await apiPost("api/transactions", body, "Операция проведена, баланс обновлён")) {
            document.getElementById("tx-amount").value = "";
            document.getElementById("tx-comment").value = "";
            await reloadAll();
        }
    });

    // Создание финансовой цели
    document.getElementById("goal-form").addEventListener("submit", async (e) => {
        e.preventDefault();
        const body = {
            title: document.getElementById("goal-title").value,
            targetAmount: document.getElementById("goal-target").value,
            deadline: document.getElementById("goal-deadline").value
        };
        if (await apiPost("api/goals", body, "Финансовая цель создана")) {
            e.target.reset();
            await reloadAll();
        }
    });

    // Создание категории
    document.getElementById("category-form").addEventListener("submit", async (e) => {
        e.preventDefault();
        const body = {
            name: document.getElementById("cat-name").value,
            type: document.getElementById("cat-type").value
        };
        if (await apiPost("api/categories", body, "Категория добавлена")) {
            e.target.reset();
            await reloadAll();
        }
    });
}

async function reloadAll() {
    const from = document.getElementById("filter-from").value;
    const to = document.getElementById("filter-to").value;
    const query = new URLSearchParams();
    if (from) query.append("from", from);
    if (to) query.append("to", to);
    const qs = query.toString() ? `?${query.toString()}` : "";

    const [accRes, catRes, goalRes, txRes, statsRes] = await Promise.all([
        fetch("api/accounts"),
        fetch("api/categories"),
        fetch("api/goals"),
        fetch(`api/transactions${qs}`),
        fetch(`api/stats${qs}`)
    ]);

    if (accRes.status === 401) {
        window.location.href = "login.html";
        return;
    }

    state.accounts = await accRes.json();
    state.categories = await catRes.json();
    state.goals = await goalRes.json();
    state.transactions = await txRes.json();
    const stats = await statsRes.json();

    renderAccounts();
    renderCategories();
    updateAccountSelects();
    updateCategorySelect();
    renderGoals();
    renderStats(stats);
    renderTransactions();
}

function renderAccounts() {
    const box = document.getElementById("accounts-list");
    let total = 0;

    if (state.accounts.length === 0) {
        box.innerHTML = `<p class="muted">У вас пока нет счетов.</p>`;
    } else {
        box.innerHTML = state.accounts.map(acc => {
            total += Number(acc.balance);
            return `
                <div class="list-item">
                    <div>
                        <strong>${esc(acc.name)}</strong>
                    </div>
                    <div style="display:flex; align-items:center; gap:10px;">
                        <strong>${fmtMoney(acc.balance)} ₽</strong>
                        <button class="btn btn-danger" onclick="deleteItem('api/accounts?id=${acc.id}', 'Счёт удалён')">Удалить</button>
                    </div>
                </div>
            `;
        }).join("");
    }
    document.getElementById("kpi-total-balance").textContent = `${fmtMoney(total)} ₽`;
}

function renderCategories() {
    const box = document.getElementById("categories-list");
    box.innerHTML = state.categories.map(cat => {
        const cls = cat.type === "INCOME" ? "tag-income" : "tag-expense";
        const sign = cat.type === "INCOME" ? "+" : "-";
        return `
            <span class="tag-badge ${cls}">
                ${sign} ${esc(cat.name)}
                <button class="tag-del" title="Удалить" onclick="deleteItem('api/categories?id=${cat.id}', 'Категория удалена')">×</button>
            </span>
        `;
    }).join("");
}

function updateAccountSelects() {
    const txAcc = document.getElementById("tx-account");
    txAcc.innerHTML = state.accounts.map(a =>
        `<option value="${a.id}">${esc(a.name)} (${fmtMoney(a.balance)} ₽)</option>`
    ).join("");
}

function updateCategorySelect() {
    const selectedType = document.getElementById("tx-type").value;
    const txCat = document.getElementById("tx-category");
    const filtered = state.categories.filter(c => c.type === selectedType);
    txCat.innerHTML = filtered.map(c =>
        `<option value="${c.id}">${esc(c.name)}</option>`
    ).join("");
}

function renderGoals() {
    const box = document.getElementById("goals-list");
    if (state.goals.length === 0) {
        box.innerHTML = `<p class="muted">Финансовые цели пока не заданы.</p>`;
        return;
    }

    const accountOptions = state.accounts.map(a =>
        `<option value="${a.id}">${esc(a.name)}</option>`
    ).join("");

    box.innerHTML = state.goals.map(g => {
        const cur = Number(g.currentAmount);
        const target = Number(g.targetAmount);
        const pct = target > 0 ? Math.min(100, Math.round((cur / target) * 100)) : 0;
        const deadlineText = g.deadline ? `до ${esc(g.deadline)}` : "без срока";
        return `
            <div class="goal-card">
                <div class="goal-top">
                    <div>
                        <strong>${esc(g.title)}</strong>
                        <span class="muted"> (${deadlineText})</span>
                    </div>
                    <button class="btn btn-danger" onclick="deleteItem('api/goals?id=${g.id}', 'Цель удалена')">Удалить</button>
                </div>
                <div class="muted">Накоплено: <strong>${fmtMoney(cur)} ₽</strong> из ${fmtMoney(target)} ₽ (${pct}%)</div>
                <div class="progress-bar"><div class="progress-fill" style="width:${pct}%"></div></div>
                <div class="goal-contribute">
                    <select id="goal-acc-${g.id}">${accountOptions}</select>
                    <input type="number" id="goal-amt-${g.id}" step="0.01" min="1" placeholder="Сумма">
                    <button class="btn btn-primary btn-sm" onclick="contributeGoal(${g.id})">Пополнить</button>
                </div>
            </div>
        `;
    }).join("");
}

async function contributeGoal(goalId) {
    const accountId = document.getElementById(`goal-acc-${goalId}`).value;
    const amount = document.getElementById(`goal-amt-${goalId}`).value;
    if (!amount || Number(amount) <= 0) {
        showAlert("Укажите сумму пополнения цели", true);
        return;
    }
    const body = { action: "contribute", goalId: String(goalId), accountId, amount };
    if (await apiPost("api/goals", body, "Цель пополнена, средства списаны со счёта")) {
        await reloadAll();
    }
}

function renderStats(stats) {
    document.getElementById("kpi-income").textContent = `+${fmtMoney(stats.totalIncome)} ₽`;
    document.getElementById("kpi-expense").textContent = `-${fmtMoney(stats.totalExpense)} ₽`;
    document.getElementById("kpi-net").textContent = `${fmtMoney(stats.netBalance)} ₽`;

    const box = document.getElementById("stats-categories");
    const map = stats.expenseByCategory || {};
    const entries = Object.entries(map);
    const totalExp = Number(stats.totalExpense) || 0;

    if (entries.length === 0) {
        box.innerHTML = `<p class="muted">За выбранный период расходов нет.</p>`;
        return;
    }

    box.innerHTML = entries.map(([catName, sum]) => {
        const val = Number(sum);
        const pct = totalExp > 0 ? Math.round((val / totalExp) * 100) : 0;
        return `
            <div class="stat-row">
                <div class="stat-row-head">
                    <span>${esc(catName)}</span>
                    <strong>${fmtMoney(val)} ₽ (${pct}%)</strong>
                </div>
                <div class="progress-bar"><div class="progress-fill" style="width:${pct}%; background:#dc2626;"></div></div>
            </div>
        `;
    }).join("");
}

function renderTransactions() {
    const tbody = document.getElementById("tx-table-body");
    document.getElementById("tx-count").textContent = `Всего: ${state.transactions.length}`;

    if (state.transactions.length === 0) {
        tbody.innerHTML = `<tr><td colspan="7" class="muted">Операций за выбранный период нет</td></tr>`;
        return;
    }

    tbody.innerHTML = state.transactions.map(tx => {
        const isInc = tx.type === "INCOME";
        const typeLabel = isInc ? "Доход" : "Расход";
        const cls = isInc ? "text-income" : "text-expense";
        const sign = isInc ? "+" : "-";
        return `
            <tr>
                <td>${esc(tx.transactionDate)}</td>
                <td class="${cls}">${typeLabel}</td>
                <td>${esc(tx.categoryName)}</td>
                <td>${esc(tx.accountName)}</td>
                <td>${esc(tx.comment || "—")}</td>
                <td class="${cls}">${sign}${fmtMoney(tx.amount)} ₽</td>
                <td>
                    <button class="btn btn-danger" onclick="deleteItem('api/transactions?id=${tx.id}', 'Операция удалена, баланс счёта восстановлен')">Удалить</button>
                </td>
            </tr>
        `;
    }).join("");
}

async function apiPost(url, payload, successMsg) {
    try {
        const res = await fetch(url, {
            method: "POST",
            headers: { "Content-Type": "application/json; charset=UTF-8" },
            body: JSON.stringify(payload)
        });
        const data = await res.json();
        if (!res.ok) {
            showAlert(data.error || "Ошибка выполнения запроса", true);
            return false;
        }
        showAlert(successMsg, false);
        return true;
    } catch (e) {
        showAlert("Ошибка соединения с сервером", true);
        return false;
    }
}

async function deleteItem(url, successMsg) {
    try {
        const res = await fetch(url, { method: "DELETE" });
        const data = await res.json();
        if (!res.ok) {
            showAlert(data.error || "Ошибка удаления", true);
            return;
        }
        showAlert(successMsg, false);
        await reloadAll();
    } catch (e) {
        showAlert("Ошибка соединения с сервером", true);
    }
}

function fmtMoney(val) {
    return Number(val || 0).toLocaleString("ru-RU", {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    });
}

function esc(str) {
    return String(str ?? "")
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;");
}

function showAlert(text, isError) {
    const el = document.getElementById("global-alert");
    el.textContent = text;
    el.className = "alert " + (isError ? "alert-error" : "alert-success");
    setTimeout(() => {
        el.className = "alert hidden";
    }, 4000);
}