// Report page: live AI suggestion while typing, and "use my location".

const textBox = document.getElementById('text');
const suggestionBox = document.getElementById('suggestion');
const charCount = document.getElementById('char-count');
let timer = null;

function label(value) {
    const text = String(value).replace(/_/g, ' ');
    return text.charAt(0).toUpperCase() + text.slice(1);
}

// build the suggestion with DOM methods (not innerHTML) so user text cannot run as HTML
function addRow(list, name, value) {
    const dt = document.createElement('dt');
    dt.textContent = name;
    const dd = document.createElement('dd');
    if (value instanceof Node) {
        dd.appendChild(value);
    } else {
        dd.textContent = value;
    }
    list.append(dt, dd);
}

function showSuggestion(data) {
    const list = document.createElement('dl');

    let type = label(data.category);
    if (data.rule) {
        type += ' (rule: clear request; the model said ' + label(data.model_category) + ')';
    } else if (data.unsure) {
        type += ' (unsure, ' + Math.round(data.confidence * 100) + '%; a coordinator will check)';
    } else {
        type += ' (' + Math.round(data.confidence * 100) + '% sure)';
    }
    addRow(list, 'Type', type);
    addRow(list, 'Needs', data.needs.length ? data.needs.map(label).join(', ') : 'none found');

    const urgency = document.createElement('span');
    urgency.className = 'urgency urgency-' + data.urgency;
    urgency.textContent = label(data.urgency);
    addRow(list, 'Urgency', urgency);

    addRow(list, 'Place', data.place ? data.place.name + ', ' + data.place.district : 'not found - add a village or municipality name');
    addRow(list, 'People', data.people_count !== null ? data.people_count : 'not mentioned');

    const words = document.createElement('div');
    words.className = 'words';
    Object.keys(data.top_words).forEach(function (w) {
        const span = document.createElement('span');
        span.className = 'word';
        span.textContent = w;
        words.appendChild(span);
    });
    addRow(list, 'Key words', words);

    suggestionBox.replaceChildren(list);
}

function classify() {
    const text = textBox.value.trim();
    if (text.length < 10) {
        return;
    }
    fetch(textBox.dataset.classifyUrl, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ text: text })
    })
        .then(function (response) {
            if (!response.ok) throw new Error('error ' + response.status);
            return response.json();
        })
        .then(showSuggestion)
        // the suggestion is optional, so the report can still be sent. Just say what went wrong.
        .catch(function (err) { showProblem(err.message); });
}

function showProblem(reason) {
    const p = document.createElement('p');
    p.className = 'muted';
    p.textContent = 'The AI suggestion is not available right now (' + reason + '). You can still send the report.';
    suggestionBox.replaceChildren(p);
}

textBox.addEventListener('input', function () {
    charCount.textContent = textBox.value.length;
    // wait until the user stops typing for 0.6 s
    clearTimeout(timer);
    timer = setTimeout(classify, 600);
});
charCount.textContent = textBox.value.length;
if (textBox.value) classify();

document.getElementById('locate').addEventListener('click', function () {
    const status = document.getElementById('locate-status');
    if (!navigator.geolocation) {
        status.textContent = 'Your browser cannot share location.';
        return;
    }
    status.textContent = 'Finding you...';
    navigator.geolocation.getCurrentPosition(function (pos) {
        document.getElementById('lat').value = pos.coords.latitude.toFixed(5);
        document.getElementById('lng').value = pos.coords.longitude.toFixed(5);
        status.textContent = 'Location added.';
    }, function () {
        status.textContent = 'Location not shared. That is fine, write the place in the message.';
    });
});
