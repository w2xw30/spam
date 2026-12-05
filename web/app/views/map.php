<?php
$title = 'Map';
$useMap = true;
$scripts = [asset('js/map.js')];
?>
<div class="page-head">
    <div>
        <h1>Needs map</h1>
        <p>
            <?php if ($detailed): ?>
                Open incidents. Updates every 15 seconds. <span id="updated" class="small"></span>
            <?php else: ?>
                Verified requests per district. Exact locations and messages are only shown to responders.
            <?php endif; ?>
        </p>
    </div>
</div>

<?php if ($detailed): ?>
    <div class="map-bar">
        <label for="f-category" class="sr-only">Type</label>
        <select id="f-category">
            <option value="">All types</option>
            <?php foreach (Incident::CATEGORIES as $c): ?>
                <?php if ($c === 'not_actionable') continue; ?>
                <option value="<?= $c ?>"><?= e(label($c)) ?></option>
            <?php endforeach; ?>
        </select>
        <label for="f-urgency" class="sr-only">Urgency</label>
        <select id="f-urgency">
            <option value="">Any urgency</option>
            <?php foreach (Incident::URGENCIES as $u): ?>
                <option value="<?= $u ?>"><?= e(label($u)) ?></option>
            <?php endforeach; ?>
        </select>
        <div class="legend">
            <span class="urgency urgency-critical">Critical</span>
            <span class="urgency urgency-high">High</span>
            <span class="urgency urgency-medium">Medium</span>
            <span class="urgency urgency-low">Low</span>
        </div>
    </div>
<?php endif; ?>

<div id="map" data-api="<?= url('/api/map') ?>" role="region" aria-label="Map of needs"></div>
