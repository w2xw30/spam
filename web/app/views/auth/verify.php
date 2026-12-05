<?php $title = 'Verify email'; ?>
<div class="form-narrow">
    <h1>Verify your email</h1>
    <?php if ($user['email_verified']): ?>
        <p>Your email is already verified.</p>
    <?php else: ?>
        <p class="muted">Enter the 6-digit code we sent to <?= e($user['email']) ?>.
            Verified accounts get a higher trust score on their reports.</p>
        <p class="small muted">Demo: there is no mail server, so the code is written to <span class="mono">web/storage/logs/mail.log</span>.</p>
        <form method="post" action="<?= url('/verify') ?>">
            <?= Csrf::field() ?>
            <div class="field">
                <label for="code">Code</label>
                <input type="text" id="code" name="code" inputmode="numeric" maxlength="6" required autocomplete="one-time-code">
            </div>
            <div class="button-row">
                <button type="submit">Verify</button>
                <a href="<?= url('/') ?>" class="muted small">Skip for now</a>
            </div>
        </form>
    <?php endif; ?>
</div>
