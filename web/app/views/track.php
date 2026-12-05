<?php $title = 'Track a report'; ?>
<div class="page-head">
    <div>
        <h1>Track a report</h1>
        <p>Enter the report number you were given, for example SHY-000012.</p>
    </div>
</div>

<form method="get" action="<?= url('/track') ?>" class="form-narrow button-row">
    <label for="ref" class="sr-only">Report number</label>
    <input type="text" id="ref" name="ref" value="<?= e($ref) ?>" placeholder="SHY-000012" class="grow">
    <button type="submit">Check</button>
</form>

<?php if ($incident): ?>
    <div class="panel form-medium">
        <h3><?= e(reference($incident['id'])) ?></h3>
        <dl class="facts">
            <dt>Status</dt><dd><?= status_badge($incident['status']) ?></dd>
            <dt>Place</dt><dd><?= $incident['place_name'] ? e($incident['place_name'] . ', ' . $incident['district']) : '<span class="muted">Not known yet, a coordinator may call you</span>' ?></dd>
            <dt>Reports merged</dt><dd><?= (int)$incident['report_count'] ?></dd>
            <dt>Received</dt><dd><?= e(date('j M Y, H:i', strtotime($incident['created_at']))) ?></dd>
        </dl>
        <h3>Progress</h3>
        <ul class="timeline">
            <?php foreach ($history as $h): ?>
                <li><?= e(label($h['to_status'])) ?> <span class="muted">· <?= e(time_ago($h['changed_at'])) ?></span></li>
            <?php endforeach; ?>
        </ul>
    </div>
<?php endif; ?>
