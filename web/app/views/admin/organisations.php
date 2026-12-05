<?php $title = 'Organisations'; require __DIR__ . '/_tabs.php'; ?>

<div class="detail-grid">
    <div class="table-wrap">
        <table>
            <thead><tr><th>Name</th><th>Type</th><th>Contact</th><th class="num">Members</th><th>Verified</th></tr></thead>
            <tbody>
            <?php foreach ($organisations as $o): ?>
                <tr>
                    <td><?= e($o['name']) ?></td>
                    <td><?= e(strtoupper($o['type']) === 'NGO' ? 'NGO' : ucfirst($o['type'])) ?></td>
                    <td class="muted"><?= e($o['contact']) ?></td>
                    <td class="num"><?= (int)$o['members'] ?></td>
                    <td>
                        <form method="post" action="<?= url('/admin/organisations/' . $o['id']) ?>" class="inline">
                            <?= Csrf::field() ?>
                            <input type="hidden" name="verified" value="<?= $o['verified'] ? '0' : '1' ?>">
                            <?php if ($o['verified']): ?>
                                Yes <button type="submit" class="link-button small">undo</button>
                            <?php else: ?>
                                <button type="submit" class="secondary">Verify</button>
                            <?php endif; ?>
                        </form>
                    </td>
                </tr>
            <?php endforeach; ?>
            </tbody>
        </table>
    </div>

    <aside class="panel">
        <h3>Add organisation</h3>
        <form method="post" action="<?= url('/admin/organisations') ?>">
            <?= Csrf::field() ?>
            <div class="field"><label for="name">Name</label><input type="text" id="name" name="name" required maxlength="150"></div>
            <div class="field">
                <label for="type">Type</label>
                <select id="type" name="type"><option value="ngo">NGO</option><option value="club">Club</option><option value="ward">Ward committee</option></select>
            </div>
            <div class="field"><label for="contact">Contact</label><input type="text" id="contact" name="contact" maxlength="150"></div>
            <button type="submit">Add</button>
        </form>
    </aside>
</div>
