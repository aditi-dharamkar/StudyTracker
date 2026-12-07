document.getElementById("loginForm").addEventListener("submit", async function(event) {
    event.preventDefault();

    const email = document.getElementById("email").value;
    const password = document.getElementById("password").value;
    const message = document.getElementById("message");

    message.textContent = "";
    message.className = "message";

    try {
        // First, get the CSRF token
        const csrfResponse = await fetch("/api/auth/csrf");
        const csrf = await csrfResponse.json();

        // Send login request with CSRF token
        const response = await fetch("/api/auth/login", {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                [csrf.headerName]: csrf.token
            },
            body: JSON.stringify({ email, password })
        });

        const responseText = await response.text();

        if (response.ok) {
            message.textContent = "Login successful! Redirecting...";
            message.className = "message";
            setTimeout(() => {
                window.location.href = "/";
            }, 500);
        } else {
            message.textContent = responseText || ("Login failed (Status: " + response.status + ")");
            message.className = "message error";
        }

    } catch (error) {
        message.textContent = "Login failed. Please try again.";
        message.className = "message error";
    }
});
