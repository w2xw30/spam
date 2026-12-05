<?php $title = 'Users'; require __DIR__ . '/_tabs.php'; ?>

<div class="table-wrap">
    <table>
        <thead><tr><th>Name</th><th>Email</th><th>Verified</th><th>Joined</th><th>Role, organisation, active</th></tr></thead>
        <tbody>
        <?php foreach ($users as $u): ?>
            <tr>
                <td><?= e($u['name']) ?></td>
                <td><?= e($u['email']) ?></td>
                <td><?= $u['email_verified'] ? 'Yes' : '<span class="muted">No</span>' ?></td>
                <td class="muted small"><?= e(date('j M Y', strtotime($u['created_at']))) ?></td>
                <td>
                    <?php if ($u['id'] == $user['id']): ?>
                        <span class="muted small"><?= e($u['role']) ?> (you)</span>
                    <?php else: ?>
                        <form method="post" action="<?= url('/admin/users/' . $u['id']) ?>" class="button-row">
                            <?= Csrf::field() ?>
                            <select name="role" aria-label="Role">
                                <?php foreach (User::ROLES as $r): ?>
                                    <option value="<?= $r ?>" <?= selected($u['role'], $r) ?>><?= e(ucfirst($r)) ?></option>
                                <?php endforeach; ?>
                            </select>
                            <select name="organisation_id" aria-label="Organisation">
                                <option value="0">No organisation</option>
                                <?php foreach ($organisations as $o): ?>
                                    <option value="<?= $o['id'] ?>" <?= selected($u['organisation_id'], $o['id']) ?>><?= e($o['name']) ?></option>
                                <?php endforeach; ?>
                            </select>
                            <label class="checks small"><input type="checkbox" name="is_active" <?= $u['is_active'] ? 'checked' : '' ?>> Active</label>
                            <button type="submit" class="secondary">Save</button>
                        </form>
                    <?php endif; ?>
                </td>
            </tr>
        <?php endforeach; ?>
        </tbody>
    </table>
</div>
