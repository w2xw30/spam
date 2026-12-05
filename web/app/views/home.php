<section class="intro">
    <h1>One list of who needs help, and where.</h1>
    <p>During floods, landslides and earthquakes, help requests arrive by Facebook, SMS, phone and many websites.
       Sahayog collects them in one place, sorts them, merges the duplicates and puts them on a map, so relief teams know where to go first.</p>
    <div class="button-row">
        <a class="button" href="<?= url('/report') ?>">Report a need</a>
        <a class="button secondary" href="<?= url('/track') ?>">Track a report</a>
    </div>
</section>

<div class="stats">
    <div class="stat">
        <div class="stat-value"><?= (int)$stats['open_count'] ?></div>
        <div class="stat-label">Open requests</div>
    </div>
    <div class="stat">
        <div class="stat-value"><?= (int)$stats['resolved_count'] ?></div>
        <div class="stat-label">Resolved</div>
    </div>
    <div class="stat">
        <div class="stat-value"><?= (int)$stats['places'] ?></div>
        <div class="stat-label">Places with verified needs</div>
    </div>
    <div class="stat">
        <div class="stat-value"><?= count($zones) ?></div>
        <div class="stat-label">Active disaster zones</div>
    </div>
</div>

<div class="two-col">
    <div>
        <h2>How it works</h2>
        <ol class="steps">
            <li><span>1</span><div>Anyone sends a short message: the person affected, a relative, or a ward volunteer. Photo and location are optional.</div></li>
            <li><span>2</span><div>A machine learning model reads the message and suggests the type, urgency and place.</div></li>
            <li><span>3</span><div>Reports about the same need are merged, so one team goes instead of five.</div></li>
            <li><span>4</span><div>A coordinator checks it and sends a team. You can follow the status with your report number.</div></li>
        </ol>
    </div>
    <div>
        <h2>Active disaster zones</h2>
        <?php if (!$zones): ?>
            <p class="muted">No active zones right now.</p>
        <?php else: ?>
            <ol class="steps zones">
                <?php foreach ($zones as $z): ?>
                    <li><span><?= e(ucfirst($z['disaster_type'])) ?></span><div><?= e($z['name']) ?> <span class="muted">· <?= e($z['district']) ?>, since <?= e(date('j M', strtotime($z['active_from']))) ?></span></div></li>
                <?php endforeach; ?>
            </ol>
        <?php endif; ?>
        <p class="small muted">The public <a href="<?= url('/map') ?>">map</a> shows only how many verified requests each district has. Names, phone numbers and photos are never public.</p>
    </div>
</div>
