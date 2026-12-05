<?php $title = 'AI feedback'; require __DIR__ . '/_tabs.php'; ?>

<div class="page-head">
    <p class="muted">Every time a coordinator verifies, marks fake or corrects a category, it is saved here.
       Download the CSV, save it as <span class="mono">ai/data/feedback_export.csv</span> and run
       <span class="mono">python src/retrain_from_feedback.py</span> to retrain the model.</p>
    <a class="button" href="<?= url('/admin/feedback/export') ?>">Download CSV</a>
</div>

<?php if (!$rows): ?>
    <div class="empty">No feedback yet.</div>
<?php else: ?>
    <div class="table-wrap">
        <table>
            <thead><tr><th>Message</th><th>AI said</th><th>Coordinator said</th><th>Decision</th><th>By</th><th>When</th></tr></thead>
            <tbody>
            <?php foreach ($rows as $r): ?>
                <tr>
                    <td class="summary-cell"><?= e(mb_strimwidth($r['raw_text'], 0, 110, '...')) ?></td>
                    <td><?= e(label($r['old_category'])) ?></td>
                    <td><?= e(label($r['new_category'])) ?></td>
                    <td><?= e(label($r['verdict'])) ?></td>
                    <td class="small"><?= e($r['coordinator'] ?? '-') ?></td>
                    <td class="muted small"><?= e(time_ago($r['created_at'])) ?></td>
                </tr>
            <?php endforeach; ?>
            </tbody>
        </table>
    </div>
<?php endif; ?>
