<?php $title = 'Disaster zones'; require __DIR__ . '/_tabs.php'; ?>

<div class="detail-grid">
    <div>
        <p class="muted">Reports from a district inside an active zone get +15 trust. Reports from outside get -10.</p>
        <div class="table-wrap">
            <table>
                <thead><tr><th>Name</th><th>Type</th><th>District</th><th>From</th><th>To</th><th></th></tr></thead>
                <tbody>
                <?php foreach ($zones as $z): ?>
                    <?php $active = $z['active_to'] === null || $z['active_to'] >= date('Y-m-d'); ?>
                    <tr>
                        <td><?= e($z['name']) ?></td>
                        <td><?= e(ucfirst($z['disaster_type'])) ?></td>
                        <td><?= e($z['district']) ?></td>
                        <td class="small"><?= e($z['active_from']) ?></td>
                        <td class="small"><?= $z['active_to'] ? e($z['active_to']) : '<span class="muted">ongoing</span>' ?></td>
                        <td class="right">
                            <?php if ($active): ?>
                                <form method="post" action="<?= url('/admin/zones/' . $z['id'] . '/end') ?>" class="inline">
                                    <?= Csrf::field() ?>
                                    <button type="submit" class="secondary">End</button>
                                </form>
                            <?php else: ?>
                                <span class="muted small">Ended</span>
                            <?php endif; ?>
                        </td>
                    </tr>
                <?php endforeach; ?>
                </tbody>
            </table>
        </div>
    </div>

    <aside class="panel">
        <h3>Add zone</h3>
        <form method="post" action="<?= url('/admin/zones') ?>">
            <?= Csrf::field() ?>
            <div class="field"><label for="name">Name</label><input type="text" id="name" name="name" required maxlength="150" placeholder="Koshi flood 2026"></div>
            <div class="field">
                <label for="disaster_type">Type</label>
                <select id="disaster_type" name="disaster_type">
                    <?php foreach (['flood', 'landslide', 'earthquake', 'fire', 'other'] as $t): ?>
                        <option value="<?= $t ?>"><?= ucfirst($t) ?></option>
                    <?php endforeach; ?>
                </select>
            </div>
            <div class="field">
                <label for="district">District</label>
                <select id="district" name="district" required>
                    <?php foreach ($districts as $d): ?><option value="<?= e($d) ?>"><?= e($d) ?></option><?php endforeach; ?>
                </select>
            </div>
            <div class="field"><label for="active_from">Start date</label><input type="date" id="active_from" name="active_from" value="<?= date('Y-m-d') ?>" required></div>
            <button type="submit">Add zone</button>
        </form>
    </aside>
</div>
