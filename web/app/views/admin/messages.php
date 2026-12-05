<?php $title = 'Moderation'; require __DIR__ . '/_tabs.php'; ?>

<p class="muted">The latest 100 messages. Hiding a message removes it from responders' view, but it is never deleted.</p>
<div class="table-wrap">
    <table>
        <thead><tr><th>Message</th><th>Channel</th><th>From</th><th>Incident</th><th>Received</th><th></th></tr></thead>
        <tbody>
        <?php foreach ($messages as $m): ?>
            <tr class="<?= $m['hidden'] ? 'hidden-message' : '' ?>">
                <td class="summary-cell"><?= e(mb_strimwidth($m['raw_text'], 0, 140, '...')) ?></td>
                <td><?= e(label($m['channel'])) ?></td>
                <td class="small"><?= e($m['reporter_name'] ?? $m['contact_phone'] ?? $m['contact_name'] ?? '-') ?></td>
                <td><?php if ($m['incident_id']): ?><a href="<?= url('/incidents/' . $m['incident_id']) ?>"><?= (int)$m['incident_id'] ?></a><?php endif; ?></td>
                <td class="muted small"><?= e(time_ago($m['received_at'])) ?></td>
                <td class="right">
                    <form method="post" action="<?= url('/admin/messages/' . $m['id']) ?>" class="inline">
                        <?= Csrf::field() ?>
                        <input type="hidden" name="hidden" value="<?= $m['hidden'] ? '0' : '1' ?>">
                        <button type="submit" class="secondary"><?= $m['hidden'] ? 'Show' : 'Hide' ?></button>
                    </form>
                </td>
            </tr>
        <?php endforeach; ?>
        </tbody>
    </table>
</div>
