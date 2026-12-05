const API_BASE_URL = "http://localhost:8081/api";

function showMessage(message, isSuccess = true) {
    const messageBox = document.getElementById("messageBox");
    if (!messageBox) {
        console.error("messageBox element not found in index.html");
        alert(message);
        return;
    }
    messageBox.textContent = message;
    messageBox.className = isSuccess ? "message success-message": "message error-message";
    messageBox.style.display = "block";
}

function generateId(prefix) {
    return prefix + Date.now() + Math.floor(Math.random() * 1000);
}

async function sendRequest(url, method, data = null) {
    const options = {
        method: method, headers: {"Content-Type": "application/json" }
    };
    if (data !== null) {
        options.body = JSON.stringify(data);
    }
    let response;
    try {
        response = await fetch(API_BASE_URL + url, options);
    }
    catch (error) {
        console.error("Network error:", error);
        throw new Error("Unable to connect to the server. Please check whether the backend is running.");
    }
    const responseText = await response.text();

    let result = null;
    try {
        result = responseText ? JSON.parse(responseText) : null;
    }
    catch {
        result = responseText;
    }
    console.log("API URL:", API_BASE_URL + url);
    console.log("HTTP Status:", response.status);
    console.log("API Response:", result);

    if (!response.ok) {
        let errorMessage = "Request failed";

        if (typeof result === "string" && result.trim() !== "") {
            errorMessage = result;
        }
        else if (result && typeof result === "object") {
            errorMessage =result.reason ||result.message ||result.error ||errorMessage;
        }
        throw new Error(errorMessage);
    }
    return result;
}

function addCell(row, value) {
    const cell = document.createElement("td");
    cell.textContent = value ?? "-";
    row.appendChild(cell);
}

document.getElementById("customerForm").addEventListener("submit", async function (event) {
    event.preventDefault();
    const customer = {
        customerId: generateId("CUS"),
        fullName: document.getElementById("fullName").value.trim(),
        email: document.getElementById("email").value.trim(),
        phone: document.getElementById("phone").value.trim()
    };

    try {
        await sendRequest("/customers", "POST", customer);
        showMessage("Customer created successfully.");
        this.reset();
        await loadDashboard();
        await loadCustomers();

    }
    catch (error) {
        showMessage(error.message, false);
    }
});

document.getElementById("accountForm").addEventListener("submit", async function (event) {
    event.preventDefault();
    const account = {
        accountId: generateId("ACC"),
        customer: {customerId: document.getElementById("customerId").value.trim()},
        accountType: document.getElementById("accountType").value,
        balance: 0,
        status: "ACTIVE"
    };
    try {
        await sendRequest("/accounts", "POST", account);
        showMessage("Account created successfully.");
        this.reset();
        await loadDashboard();
        await loadAccounts();

    }
    catch (error) {
        showMessage(error.message, false);
    }
});

document.getElementById("depositForm").addEventListener("submit", async function (event) {
    event.preventDefault();
    const amount = Number(document.getElementById("depositAmount").value);
    if (amount <= 0 || !Number.isFinite(amount)) {
        showMessage("Please enter a valid amount.", false);
        return;
    }
    const depositRequest = {
        transactionId: generateId("TXN"),
        accountId: document.getElementById("depositAccountId").value.trim(),
        amount: amount
    };

    try {
        await sendRequest("/transactions/deposit", "POST", depositRequest);
        showMessage("Money deposited successfully.");
        this.reset();
        await refreshAllData();
    }
     catch (error) {
        showMessage(error.message, false);
    }
});

document.getElementById("withdrawForm").addEventListener("submit", async function (event) {
    event.preventDefault();
    const amount = Number(document.getElementById("withdrawAmount").value);

    if (amount <= 0 || !Number.isFinite(amount)) {
        showMessage("Please enter a valid amount.", false);
        return;
    }
    const withdrawalRequest = {
        transactionId: generateId("TXN"),
        accountId: document.getElementById("withdrawAccountId").value.trim(),
        amount: amount
    };
    try {
        await sendRequest("/transactions/withdraw", "POST", withdrawalRequest);
        showMessage("Money withdrawn successfully.");
        this.reset();
        await refreshAllData();
    }
    catch (error) {
        showMessage(error.message, false);
    }
});

document.getElementById("transferForm").addEventListener("submit", async function (event) {
    event.preventDefault();
    const sourceAccountId = document.getElementById("sourceAccountId").value.trim();
    const destinationAccountId = document.getElementById("destinationAccountId").value.trim();
    const amount = Number(document.getElementById("transferAmount").value);

    if (sourceAccountId === destinationAccountId) {
        showMessage("Source and destination accounts cannot be the same.", false);
        return;
    }
    if (amount <= 0 || !Number.isFinite(amount)) {
        showMessage("Please enter a valid amount.", false);
        return;
    }
    const transferRequest = {
        transactionId: generateId("TXN"),
        sourceAccountId: sourceAccountId,
        destinationAccountId: destinationAccountId,
        amount: amount
    };
    try {
        await sendRequest("/transactions/transfer", "POST", transferRequest);

        showMessage("Money transferred successfully.");
        this.reset();

        await refreshAllData();

    }
    catch (error) {
        showMessage(error.message, false);
    }
});

async function loadDashboard() {
    try {
        const customers = await sendRequest("/customers", "GET");
        const accounts = await sendRequest("/accounts", "GET");
        const transactions = await sendRequest("/transactions", "GET");
        document.getElementById("customerCount").textContent = customers.length;
        document.getElementById("accountCount").textContent = accounts.length;
        document.getElementById("transactionCount").textContent = transactions.length;

        const totalBalance = accounts.reduce(function (total, account) {
            return total + Number(account.balance || 0);
        }, 0);

        document.getElementById("totalBalance").textContent = totalBalance.toFixed(2);

    }
     catch (error) {
        console.error("Dashboard loading error:", error);
    }
}

async function loadCustomers() {
    const tableBody = document.getElementById("customerTable");
    try {
        const customers = await sendRequest("/customers", "GET");
        tableBody.innerHTML = "";
        if (!customers || customers.length === 0) {
            tableBody.innerHTML ='<tr><td colspan="4">No customers found.</td></tr>';
            return;
        }

        customers.forEach(function (customer) {
            const row = document.createElement("tr");

            addCell(row, customer.customerId);
            addCell(row, customer.fullName);
            addCell(row, customer.email);
            addCell(row, customer.phone);
            tableBody.appendChild(row);
        });

    }
    catch (error) {
        console.error("Customer loading error:", error);
        tableBody.innerHTML ='<tr><td colspan="4">Unable to load customers.</td></tr>';
    }
}

async function loadAccounts() {
    const tableBody = document.getElementById("accountTable");

    try {
        const accounts = await sendRequest("/accounts", "GET");
        tableBody.innerHTML = "";
        if (!accounts || accounts.length === 0) {
            tableBody.innerHTML ='<tr><td colspan="5">No accounts found.</td></tr>';
            return;
        }

        accounts.forEach(function (account) {
            const row = document.createElement("tr");
            addCell(row, account.accountId);
            addCell(row, account.customer?.customerId);
            addCell(row, account.accountType);
            addCell(row, "₹" + Number(account.balance || 0).toFixed(2));
            addCell(row, account.status);
            tableBody.appendChild(row);
        });

    }
     catch (error) {
        console.error("Account loading error:", error);
        tableBody.innerHTML ='<tr><td colspan="5">Unable to load accounts.</td></tr>';
    }
}

async function loadTransactions() {
    const tableBody = document.getElementById("transactionTable");
    try {
        const transactions = await sendRequest("/transactions", "GET");
        tableBody.innerHTML = "";
        if (!transactions || transactions.length === 0) {
            tableBody.innerHTML ='<tr><td colspan="7">No transactions found.</td></tr>';
            return;
        }

        transactions.forEach(function (transaction) {
            const row = document.createElement("tr");
            addCell(row, transaction.transactionId);
            addCell(row, transaction.transactionType);
            addCell(row, transaction.sourceAccountId);
            addCell(row, transaction.destAccountId);
            addCell(row, "₹" + Number(transaction.amount || 0).toFixed(2));
            addCell(row, transaction.status);
            addCell(row, transaction.createdAt);

            tableBody.appendChild(row);
        });

    }
    catch (error) {
        console.error("Transaction loading error:", error);
        tableBody.innerHTML ='<tr><td colspan="7">Unable to load transactions.</td></tr>';
    }
}

async function refreshAllData() {
    await loadDashboard();
    await loadCustomers();
    await loadAccounts();
    await loadTransactions();
}
document.getElementById("refreshTransactions").addEventListener("click", function () {
    loadTransactions();
});
document.addEventListener("DOMContentLoaded", function () {
    refreshAllData();
});
