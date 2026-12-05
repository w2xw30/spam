<?php $title = 'Log in'; ?>
<div class="form-narrow">
    <h1>Log in</h1>
    <p class="muted">For volunteers, coordinators and people who have reported before.</p>

    <form method="post" action="<?= url('/login') ?>">
        <?= Csrf::field() ?>
        <div class="field">
            <label for="email">Email</label>
            <input type="email" id="email" name="email" value="<?= e(old('email')) ?>" required autocomplete="email">
        </div>
        <div class="field">
            <label for="password">Password</label>
            <input type="password" id="password" name="password" required autocomplete="current-password">
        </div>
        <button type="submit">Log in</button>
    </form>
    <p class="small muted">No account? <a href="<?= url('/register') ?>">Create one</a>. You can also <a href="<?= url('/report') ?>">report without an account</a>.</p>
</div>
