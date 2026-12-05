<?php $title = 'Bulk paste'; ?>
<div class="page-head">
    <div>
        <h1>Bulk paste social media posts</h1>
        <p>Copy posts from Facebook, Twitter or WhatsApp groups. Leave an empty line between posts. Up to 50 at a time.</p>
    </div>
</div>

<form method="post" action="<?= url('/report/bulk') ?>" class="form-medium">
    <?= Csrf::field() ?>
    <div class="field">
        <label for="posts">Posts</label>
        <textarea id="posts" name="posts" rows="12" required placeholder="Need food for 30 families in Melamchi, road blocked.

Urgent!! house collapsed at Barhabise, 2 people stuck inside.

Our club is collecting blankets for flood victims, call 98XXXXXXXX."><?= e(old('posts')) ?></textarea>
    </div>
    <button type="submit">Process posts</button>
</form>

<?php if ($results): ?>
    <h2>Results</h2>
    <div class="table-wrap">
        <table>
            <thead>
            <tr><th>Post</th><th>Type</th><th>Urgency</th><th>Place</th><th>Result</th></tr>
            </thead>
            <tbody>
            <?php foreach ($results as $r): ?>
                <tr>
                    <td class="summary-cell"><?= e(mb_strimwidth($r['text'], 0, 120, '...')) ?></td>
                    <td><?= e(label($r['category'])) ?></td>
                    <td><?= urgency_badge($r['urgency']) ?></td>
                    <td><?= $r['place'] ? e($r['place']) : '<span class="muted">Unknown</span>' ?></td>
                    <td>
                        <a href="<?= url('/incidents/' . $r['incident_id']) ?>"><?= e(reference($r['incident_id'])) ?></a>
                        <span class="muted small"><?= $r['merged'] ? 'merged' : 'new' ?></span>
                    </td>
                </tr>
            <?php endforeach; ?>
            </tbody>
        </table>
    </div>
<?php endif; ?>
