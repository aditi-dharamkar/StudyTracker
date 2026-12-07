document.getElementById("registerForm").addEventListener("submit", async function(event) {
    event.preventDefault();

    const user = {
        name: document.getElementById("name").value,
        email: document.getElementById("email").value,
        password: document.getElementById("password").value
    };

    const message = document.getElementById("message");
    message.textContent = "";
    message.className = "message";

    try {
        // First, get the CSRF token
        const csrfResponse = await fetch("/api/auth/csrf");
        const csrf = await csrfResponse.json();

        // Send registration request
        const response = await fetch("/api/auth/register", {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                [csrf.headerName]: csrf.token
            },
            body: JSON.stringify(user)
        });

        const responseText = await response.text();
        message.textContent = responseText;

        if (response.ok) {
            message.className = "message";
            setTimeout(() => {
                window.location.href = "login.html";
            }, 1000);
        } else {
            message.className = "message error";
        }

    } catch (error) {
        message.textContent = "Registration failed. Please try again.";
        message.className = "message error";
    }
});
