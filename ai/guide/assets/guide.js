// Shared navigation, copy buttons and saved checklists for the Sahayog AI guide.
const PAGES = [
  ["index.html", "", "Start here: the plan"],
  ["group", "Foundations"],
  ["00-setup.html", "0", "Set up your tools"],
  ["01-ml-basics.html", "1", "How ML works (the ideas)"],
  ["group", "Build the model"],
  ["02-data.html", "2", "Prepare the data"],
  ["03-eda.html", "3", "Explore the data (EDA)"],
  ["04-text-to-numbers.html", "4", "Text into numbers (TF-IDF)"],
  ["05-first-model.html", "5", "Your first model"],
  ["06-evaluation.html", "6", "Measure it honestly"],
  ["07-compare-tune.html", "7", "Compare & tune models"],
  ["08-explain-errors.html", "8", "Explain it & study errors"],
  ["results-explained.html", "★", "Is the model good? (plain words)"],
  ["group", "Put it in Sahayog"],
  ["09-export-php.html", "9", "Export to PHP"],
  ["10-rules.html", "10", "Rules: need, urgency, place"],
  ["11-trust-retrain.html", "11", "Trust score & retraining"],
  ["group", "Finish"],
  ["12-report-viva.html", "12", "Report, demo & viva"],
  ["group", "Reference"],
  ["toolkit.html", "T", "Toolkit: Python, pandas, NumPy, PHP"],
  ["troubleshooting.html", "?", "Troubleshooting"],
  ["glossary.html", "A–Z", "Glossary"],
];

(function () {
  const here = location.pathname.split("/").pop() || "index.html";
  const done = JSON.parse(localStorage.getItem("sahayog-done") || "{}");

  // sidebar
  const nav = document.getElementById("side");
  if (nav) {
    let html = '<div class="brand">Sahayog AI guide<small>Learn it while you build it</small></div><ol>';
    for (const p of PAGES) {
      if (p[0] === "group") { html += `<li class="group">${p[1]}</li>`; continue; }
      const cls = [p[0] === here ? "current" : "", done[p[0]] ? "done" : ""].join(" ");
      html += `<li><a class="${cls}" href="${p[0]}"><span class="num">${p[1]}</span><span>${p[2]}</span></a></li>`;
    }
    nav.innerHTML = html + "</ol>";
  }

  // previous / next
  const real = PAGES.filter(p => p[0] !== "group");
  const i = real.findIndex(p => p[0] === here);
  const pager = document.querySelector(".pager");
  if (pager && i >= 0) {
    const prev = real[i - 1], next = real[i + 1];
    pager.innerHTML =
      (prev ? `<a href="${prev[0]}">← ${prev[2]}</a>` : "<span></span>") +
      (next ? `<a href="${next[0]}">${next[2]} →</a>` : "<span></span>");
  }

  // copy buttons
  document.querySelectorAll("pre:not(.output)").forEach(pre => {
    const b = document.createElement("button");
    b.className = "copy"; b.textContent = "Copy";
    b.onclick = () => {
      navigator.clipboard.writeText(pre.querySelector("code").innerText).then(() => {
        b.textContent = "Copied"; setTimeout(() => (b.textContent = "Copy"), 1200);
      });
    };
    pre.appendChild(b);
  });

  // checklists remember their state; a fully ticked page is marked done in the sidebar
  const boxes = document.querySelectorAll(".checklist input[type=checkbox]");
  const key = "sahayog-check-" + here;
  const saved = JSON.parse(localStorage.getItem(key) || "{}");
  const update = () => {
    const all = [...boxes];
    done[here] = all.length > 0 && all.every(b => b.checked);
    localStorage.setItem("sahayog-done", JSON.stringify(done));
    const link = nav && nav.querySelector("a.current");
    if (link) link.classList.toggle("done", done[here]);
  };
  boxes.forEach((b, n) => {
    b.checked = !!saved[n];
    b.addEventListener("change", () => { saved[n] = b.checked; localStorage.setItem(key, JSON.stringify(saved)); update(); });
  });
  if (boxes.length) update();
})();
