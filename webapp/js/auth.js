const tabLogin = document.getElementById("tab-login");
const tabRegister = document.getElementById("tab-register");
const loginForm = document.getElementById("login-form");
const registerForm = document.getElementById("register-form");
const authMessage = document.getElementById("auth-message");

// Если пользователь уже авторизован — сразу переходим в личный кабинет
fetch("api/auth")
    .then(res => {
        if (res.ok) {
            window.location.href = "index.html";
        }
    })
    .catch(() => {});

tabLogin.addEventListener("click", () => {
    tabLogin.classList.add("active");
    tabRegister.classList.remove("active");
    loginForm.classList.remove("hidden");
    registerForm.classList.add("hidden");
    hideMsg();
});

tabRegister.addEventListener("click", () => {
    tabRegister.classList.add("active");
    tabLogin.classList.remove("active");
    registerForm.classList.remove("hidden");
    loginForm.classList.add("hidden");
    hideMsg();
});

loginForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    const payload = {
        action: "login",
        email: document.getElementById("login-email").value,
        password: document.getElementById("login-password").value
    };
    await sendAuthRequest(payload);
});

registerForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    const payload = {
        action: "register",
        fullName: document.getElementById("reg-name").value,
        email: document.getElementById("reg-email").value,
        password: document.getElementById("reg-password").value
    };
    await sendAuthRequest(payload);
});

async function sendAuthRequest(payload) {
    hideMsg();
    try {
        const res = await fetch("api/auth", {
            method: "POST",
            headers: { "Content-Type": "application/json; charset=UTF-8" },
            body: JSON.stringify(payload)
        });
        const data = await res.json();
        if (!res.ok) {
            showMsg(data.error || "Ошибка авторизации", true);
            return;
        }
        window.location.href = "index.html";
    } catch (err) {
        showMsg("Ошибка соединения с сервером Tomcat", true);
    }
}

function showMsg(text, isError) {
    authMessage.textContent = text;
    authMessage.className = "alert " + (isError ? "alert-error" : "alert-success");
}

function hideMsg() {
    authMessage.className = "alert hidden";
}