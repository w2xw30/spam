<?php $title = 'My reports'; ?>
<div class="page-head">
    <div>
        <h1>My reports</h1>
        <p>Status updates appear here as coordinators and teams work on them.</p>
    </div>
    <a class="button" href="<?= url('/report') ?>">New report</a>
</div>

<?php if (!$user['email_verified']): ?>
    <div class="flash">Your email is not verified yet. <a href="<?= url('/verify') ?>">Verify it</a> so your reports are trusted more.</div>
<?php endif; ?>

<?php if (!$incidents): ?>
    <div class="empty">You have not sent any reports yet.</div>
<?php else: ?>
    <div class="table-wrap">
        <table>
            <thead>
            <tr><th>Report</th><th>Message</th><th>Place</th><th>Status</th><th>Sent</th><th></th></tr>
            </thead>
            <tbody>
            <?php foreach ($incidents as $i): ?>
                <tr>
                    <td class="mono"><?= e(reference($i['id'])) ?></td>
                    <td class="summary-cell"><?= e(mb_strimwidth($i['summary'], 0, 110, '...')) ?></td>
                    <td><?= $i['place_name'] ? e($i['place_name']) : '<span class="muted">Unknown</span>' ?></td>
                    <td><?= status_badge($i['status']) ?></td>
                    <td class="muted"><?= e(time_ago($i['created_at'])) ?></td>
                    <td class="right">
                        <?php if ($i['status'] === 'resolved' && !$i['reporter_confirmed']): ?>
                            <form method="post" action="<?= url('/my-reports/' . $i['id'] . '/confirm') ?>" class="inline">
                                <?= Csrf::field() ?>
                                <button type="submit" class="secondary">Help arrived</button>
                            </form>
                        <?php elseif ($i['reporter_confirmed']): ?>
                            <span class="small muted">Confirmed</span>
                        <?php endif; ?>
                    </td>
                </tr>
            <?php endforeach; ?>
            </tbody>
        </table>
    </div>
<?php endif; ?>
