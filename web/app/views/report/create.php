<?php
$title = 'Report a need';
$scripts = [asset('js/report.js')];
?>
<div class="page-head">
    <div>
        <h1>Report a need</h1>
        <p>Write it the way you would text a friend. Say what is needed, where, and how many people.</p>
    </div>
</div>

<div class="detail-grid">
    <form method="post" action="<?= url('/report') ?>" enctype="multipart/form-data" id="report-form">
        <?= Csrf::field() ?>
        <div class="field">
            <label for="text">Message</label>
            <textarea id="text" name="text" maxlength="1000" required
                      data-classify-url="<?= url('/api/classify') ?>"
                      placeholder="Example: 2 people trapped under a collapsed house in Barhabise, Sindhupalchok. Need rescue and an ambulance."><?= e(old('text')) ?></textarea>
            <div class="hint"><span id="char-count">0</span>/1000</div>
        </div>

        <div class="row">
            <div class="field">
                <label for="contact_name">Name of the person who needs help <span class="hint">(if not you)</span></label>
                <input type="text" id="contact_name" name="contact_name" value="<?= e(old('contact_name')) ?>" maxlength="100">
            </div>
            <div class="field">
                <label for="contact_phone">Phone to call back <?= $user ? '<span class="hint">(optional)</span>' : '' ?></label>
                <input type="tel" id="contact_phone" name="contact_phone" value="<?= e(old('contact_phone', $user['phone'] ?? '')) ?>" <?= $user ? '' : 'required' ?>>
            </div>
        </div>

        <div class="row">
            <div class="field">
                <label for="photo">Photo <span class="hint">(optional, JPG/PNG, max 3 MB)</span></label>
                <input type="file" id="photo" name="photo" accept="image/jpeg,image/png,image/webp">
            </div>
            <div class="field">
                <label>Location <span class="hint">(optional)</span></label>
                <div class="button-row">
                    <button type="button" class="secondary" id="locate">Use my location</button>
                    <span id="locate-status" class="small muted"></span>
                </div>
                <input type="hidden" name="lat" id="lat" value="<?= e(old('lat')) ?>">
                <input type="hidden" name="lng" id="lng" value="<?= e(old('lng')) ?>">
            </div>
        </div>

        <button type="submit">Send report</button>
        <?php if (!$user): ?>
            <p class="small muted">You are not logged in. You will get a report number to track it.
               Reports from <a href="<?= url('/register') ?>">verified accounts</a> are trusted more.</p>
        <?php endif; ?>
    </form>

    <aside>
        <h3>What Sahayog understood</h3>
        <div class="suggestion" id="suggestion" aria-live="polite">
            <span class="muted">Start typing and the AI suggestion will appear here.</span>
        </div>
        <p class="small muted">This is only a suggestion. A coordinator checks every report before a team is sent.</p>
    </aside>
</div>
