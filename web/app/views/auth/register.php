<?php $title = 'Create account'; ?>
<div class="form-narrow">
    <h1>Create an account</h1>
    <p class="muted">Coordinator and operator accounts are given by an admin.</p>

    <form method="post" action="<?= url('/register') ?>">
        <?= Csrf::field() ?>
        <div class="field">
            <label for="name">Full name</label>
            <input type="text" id="name" name="name" value="<?= e(old('name')) ?>" required maxlength="100" autocomplete="name">
        </div>
        <div class="field">
            <label for="email">Email</label>
            <input type="email" id="email" name="email" value="<?= e(old('email')) ?>" required autocomplete="email">
        </div>
        <div class="field">
            <label for="phone">Phone <span class="hint">(optional)</span></label>
            <input type="tel" id="phone" name="phone" value="<?= e(old('phone')) ?>" autocomplete="tel">
        </div>
        <div class="field">
            <label for="role">I want to</label>
            <select id="role" name="role">
                <option value="reporter" <?= selected(old('role'), 'reporter') ?>>Report needs and follow them</option>
                <option value="volunteer" <?= selected(old('role'), 'volunteer') ?>>Volunteer</option>
            </select>
        </div>
        <div class="field">
            <label for="password">Password <span class="hint">(at least 8 characters)</span></label>
            <input type="password" id="password" name="password" required minlength="8" autocomplete="new-password">
        </div>
        <div class="field">
            <label for="password_confirm">Repeat password</label>
            <input type="password" id="password_confirm" name="password_confirm" required autocomplete="new-password">
        </div>
        <button type="submit">Create account</button>
    </form>
    <p class="small muted">Already have one? <a href="<?= url('/login') ?>">Log in</a>.</p>
</div>
