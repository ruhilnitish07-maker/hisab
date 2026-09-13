/**
 * Hisaab backend
 * - Receives UPI transactions posted by the Android app's notification listener
 * - Stores them (simple JSON file for now — swap for a real DB before shipping)
 * - Runs AI categorization (necessary vs faltu) via the Anthropic API
 *
 * Run:
 *   npm install
 *   cp .env.example .env   # then fill in ANTHROPIC_API_KEY
 *   node server.js
 */

const express = require("express");
const fs = require("fs");
const path = require("path");
require("dotenv").config();

const app = express();
app.use(express.json());

const DB_FILE = path.join(__dirname, "transactions.json");
if (!fs.existsSync(DB_FILE)) fs.writeFileSync(DB_FILE, "[]");

function readTransactions() {
  return JSON.parse(fs.readFileSync(DB_FILE, "utf-8"));
}
function writeTransactions(list) {
  fs.writeFileSync(DB_FILE, JSON.stringify(list, null, 2));
}

// Called by the Android NotificationListenerService for every new UPI debit
app.post("/api/transactions", (req, res) => {
  const { amount, merchant, raw_text, source_app, timestamp } = req.body;
  if (!amount || !merchant) {
    return res.status(400).json({ error: "amount and merchant are required" });
  }
  const list = readTransactions();
  const tx = {
    id: `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`,
    amount,
    merchant,
    raw_text: raw_text || "",
    source_app: source_app || "unknown",
    timestamp: timestamp || Date.now(),
    category: null,
    flag: null,
  };
  list.push(tx);
  writeTransactions(list);
  res.json({ ok: true, transaction: tx });
});

// Fetch all stored transactions (app calls this to show the list)
app.get("/api/transactions", (req, res) => {
  res.json(readTransactions());
});

// Delete one transaction
app.delete("/api/transactions/:id", (req, res) => {
  const list = readTransactions().filter((t) => t.id !== req.params.id);
  writeTransactions(list);
  res.json({ ok: true });
});

// Run AI categorization over current month's transactions + a budget number
app.post("/api/analyze", async (req, res) => {
  const { budget } = req.body;
  const list = readTransactions();
  if (list.length === 0) {
    return res.json({ items: [], summary: "No transactions yet.", suggestions: [] });
  }

  const totalSpent = list.reduce((s, t) => s + t.amount, 0);
  const txLines = list
    .map((t, i) => `${i}. ₹${t.amount} - ${t.merchant}`)
    .join("\n");

  const prompt = `You are helping a college student in India review their UPI spending.
Monthly budget: ₹${budget}. Total spent so far: ₹${totalSpent}.

Transactions:
${txLines}

For each transaction (by index), decide "necessary" or "faltu" (wasteful) spending, a short category, and a reason under 10 words.
Then write a 2-3 sentence summary and 2-3 concrete suggestions to cut faltu spending.

Respond with ONLY raw JSON in this exact shape, no markdown fences, no preamble:
{"items":[{"index":0,"category":"...","flag":"necessary|faltu","reason":"..."}],"summary":"...","suggestions":["...","..."]}`;

  try {
    const response = await fetch("https://api.anthropic.com/v1/messages", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "x-api-key": process.env.ANTHROPIC_API_KEY,
        "anthropic-version": "2023-06-01",
      },
      body: JSON.stringify({
        model: "claude-sonnet-4-6",
        max_tokens: 1000,
        messages: [{ role: "user", content: prompt }],
      }),
    });
    const data = await response.json();
    const text = (data.content || [])
      .map((b) => b.text || "")
      .join("")
      .replace(/```json|```/g, "")
      .trim();
    const parsed = JSON.parse(text);

    // Save categorization back onto stored transactions
    parsed.items.forEach((item) => {
      if (list[item.index]) {
        list[item.index].category = item.category;
        list[item.index].flag = item.flag;
        list[item.index].reason = item.reason;
      }
    });
    writeTransactions(list);

    res.json(parsed);
  } catch (err) {
    console.error(err);
    res.status(500).json({ error: "AI analysis failed" });
  }
});

const PORT = process.env.PORT || 3000;
app.listen(PORT, () => console.log(`Hisaab backend running on port ${PORT}`));
