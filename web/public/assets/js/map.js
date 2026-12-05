// Live needs map with Leaflet + OpenStreetMap. Asks the server for new data every 15 seconds.

const mapBox = document.getElementById('map');
const map = L.map('map').setView([28.2, 84.1], 7);   // centre of Nepal

L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 18,
    attribution: '&copy; OpenStreetMap contributors'
}).addTo(map);

const layer = L.layerGroup().addTo(map);
let zoomedOnce = false;
const colours = { critical: '#b4231b', high: '#c25a0a', medium: '#8a6d00', low: '#5f6368' };

function label(value) {
    const text = String(value).replace(/_/g, ' ');
    return text.charAt(0).toUpperCase() + text.slice(1);
}

// popup content built with DOM methods so message text cannot inject HTML
function popupFor(pin) {
    const box = document.createElement('div');
    const link = document.createElement('a');
    link.href = pin.url;
    link.textContent = pin.ref;
    const title = document.createElement('strong');
    title.appendChild(link);
    box.appendChild(title);

    const lines = [
        label(pin.urgency) + ' · ' + label(pin.category) + ' · ' + label(pin.status),
        pin.place,
        pin.needs ? 'Needs: ' + pin.needs.split(',').map(label).join(', ') : '',
        pin.reports + ' report(s) · trust ' + pin.trust,
        pin.summary
    ];
    lines.forEach(function (text) {
        if (!text) return;
        const div = document.createElement('div');
        div.textContent = text;
        box.appendChild(div);
    });
    return box;
}

function draw(data) {
    layer.clearLayers();

    if (data.mode === 'public') {
        data.districts.forEach(function (d) {
            L.circleMarker([d.lat, d.lng], {
                radius: 6 + Math.min(d.count, 20),
                color: '#1c1c1c', weight: 1, fillColor: '#1c1c1c', fillOpacity: 0.25
            }).bindTooltip(d.district + ': ' + d.count + ' verified request(s)').addTo(layer);
        });
        return;
    }

    // several incidents can share a place, so spread them a little
    const seen = {};
    data.pins.forEach(function (pin) {
        const key = pin.lat + ',' + pin.lng;
        seen[key] = (seen[key] || 0) + 1;
        const shift = (seen[key] - 1) * 0.004;
        L.circleMarker([pin.lat + shift, pin.lng + shift], {
            radius: pin.urgency === 'critical' ? 9 : 7,
            color: '#ffffff', weight: 1.5,
            fillColor: colours[pin.urgency], fillOpacity: 0.9
        }).bindPopup(popupFor(pin)).addTo(layer);
    });

    // first time only: zoom to where the incidents are
    if (!zoomedOnce && data.pins.length) {
        map.fitBounds(data.pins.map(function (p) { return [p.lat, p.lng]; }), { padding: [40, 40], maxZoom: 11 });
        zoomedOnce = true;
    }

    const updated = document.getElementById('updated');
    if (updated) updated.textContent = '(last update ' + data.updated + ', ' + data.pins.length + ' shown)';
}

function load() {
    const params = new URLSearchParams();
    const category = document.getElementById('f-category');
    const urgency = document.getElementById('f-urgency');
    if (category && category.value) params.set('category', category.value);
    if (urgency && urgency.value) params.set('urgency', urgency.value);

    fetch(mapBox.dataset.api + '?' + params.toString())
        .then(function (r) { return r.json(); })
        .then(draw)
        .catch(function () { /* try again on the next poll */ });
}

['f-category', 'f-urgency'].forEach(function (id) {
    const el = document.getElementById(id);
    if (el) el.addEventListener('change', load);
});

load();
setInterval(load, 15000);
