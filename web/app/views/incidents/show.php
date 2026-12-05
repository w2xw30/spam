<?php
$title = reference($incident['id']);
$canManage = Auth::is('coordinator', 'admin');
$canSeePrivate = Auth::is('coordinator', 'operator', 'admin');
?>
<p class="small"><a href="<?= url('/incidents') ?>">&larr; All incidents</a></p>

<div class="page-head">
    <div>
        <h1><?= e(reference($incident['id'])) ?> <?= status_badge($incident['status']) ?></h1>
        <p><?= e(label($incident['category'])) ?> · received <?= e(time_ago($incident['created_at'])) ?></p>
    </div>
</div>

<div class="detail-grid">
    <div>
        <dl class="facts">
            <dt>Urgency</dt><dd><?= urgency_badge($incident['urgency']) ?></dd>
            <dt>Needs</dt><dd><?= needs_text($incident['needs']) ?></dd>
            <dt>Place</dt><dd><?= $incident['place_name'] ? e($incident['place_name'] . ', ' . $incident['district']) : '<span class="muted">Unknown, call back to ask</span>' ?></dd>
            <dt>People</dt><dd><?= $incident['people_count'] !== null ? (int)$incident['people_count'] : '<span class="muted">Not mentioned</span>' ?></dd>
            <dt>Reports</dt><dd><?= (int)$incident['report_count'] ?> <?= $incident['report_count'] > 1 ? '<span class="muted">(duplicates merged)</span>' : '' ?></dd>
            <?php if ($assignment): ?>
                <dt>Team</dt><dd><?= e($assignment['team_name']) ?> <span class="muted">· assigned <?= e(time_ago($assignment['assigned_at'])) ?><?= $assignment['eta_minutes'] ? ', ETA ' . (int)$assignment['eta_minutes'] . ' min' : '' ?></span></dd>
            <?php endif; ?>
            <?php if ($incident['reporter_confirmed']): ?>
                <dt>Reporter</dt><dd>Confirmed help arrived</dd>
            <?php endif; ?>
        </dl>

        <h2>Messages</h2>
        <div class="panel">
            <?php foreach ($messages as $m): ?>
                <div class="message <?= $m['hidden'] ? 'hidden-message' : '' ?>">
                    <div class="message-text"><?= e($m['raw_text']) ?></div>
                    <div class="message-meta">
                        <?= e(label($m['channel'])) ?> · <?= e(date('j M, H:i', strtotime($m['received_at']))) ?>
                        <?php if ($canSeePrivate): ?>
                            <?php if ($m['reporter_name']): ?> · by <?= e($m['reporter_name']) ?><?php endif; ?>
                            <?php if ($m['contact_name']): ?> · for <?= e($m['contact_name']) ?><?php endif; ?>
                            <?php if ($m['contact_phone']): ?> · <span class="mono"><?= e($m['contact_phone']) ?></span><?php endif; ?>
                        <?php endif; ?>
                        <?php if ($m['hidden']): ?> · hidden by admin<?php endif; ?>
                    </div>
                    <?php if ($m['predicted']): ?>
                        <div class="message-meta">
                            AI: <?= e(label($m['predicted'])) ?> (<?= round($m['confidence'] * 100) ?>%)
                            <?php $words = json_decode($m['top_words'] ?? '[]', true) ?: []; ?>
                            <?php if ($words): ?>
                                <span class="words">
                                    <?php foreach (array_keys($words) as $w): ?><span class="word"><?= e($w) ?></span><?php endforeach; ?>
                                </span>
                            <?php endif; ?>
                        </div>
                    <?php endif; ?>
                    <?php if ($m['photo_path'] && $canSeePrivate): ?>
                        <img src="<?= url('/photo/' . $m['id']) ?>" alt="Photo sent with the report" loading="lazy">
                    <?php endif; ?>
                </div>
            <?php endforeach; ?>
        </div>

        <h2 id="comments">Comments</h2>
        <?php foreach ($comments as $c): ?>
            <div class="comment">
                <strong><?= e($c['user_name']) ?></strong> <span class="muted small"><?= e($c['role']) ?> · <?= e(time_ago($c['created_at'])) ?></span>
                <div><?= nl2br(e($c['body'])) ?></div>
            </div>
        <?php endforeach; ?>
        <form method="post" action="<?= url('/incidents/' . $incident['id'] . '/comment') ?>" class="form-medium">
            <?= Csrf::field() ?>
            <div class="field">
                <label for="body" class="sr-only">Add a comment</label>
                <textarea id="body" name="body" rows="3" maxlength="1000" required placeholder="Add a note for the team"></textarea>
            </div>
            <button type="submit" class="secondary">Add comment</button>
        </form>
    </div>

    <aside>
        <?php if ($canManage && $nextStatuses): ?>
            <div class="panel">
                <h3>Change status</h3>
                <form method="post" action="<?= url('/incidents/' . $incident['id'] . '/status') ?>">
                    <?= Csrf::field() ?>
                    <input type="hidden" name="version" value="<?= (int)$incident['version'] ?>">
                    <div class="field">
                        <label for="note">Note <span class="hint">(optional)</span></label>
                        <input type="text" id="note" name="note" maxlength="255">
                    </div>
                    <div class="button-row">
                        <?php foreach ($nextStatuses as $s): ?>
                            <?php if ($s === 'assigned') continue; // assigning is done in the Relief Desk ?>
                            <button type="submit" name="status" value="<?= $s ?>" class="<?= $s === 'fake' ? 'danger' : ($s === 'verified' ? '' : 'secondary') ?>">
                                <?= $s === 'fake' ? 'Mark fake' : ($s === 'new' ? 'Reopen' : e(label($s))) ?>
                            </button>
                        <?php endforeach; ?>
                    </div>
                </form>
                <?php if (in_array('assigned', $nextStatuses)): ?>
                    <p class="small muted">Assign a team from the Relief Desk app.</p>
                <?php endif; ?>
            </div>
        <?php endif; ?>

        <?php if ($canManage): ?>
            <div class="panel">
                <h3>Correct the AI</h3>
                <form method="post" action="<?= url('/incidents/' . $incident['id'] . '/category') ?>" class="button-row">
                    <?= Csrf::field() ?>
                    <select name="category" aria-label="Category" class="grow">
                        <?php foreach (Incident::CATEGORIES as $c): ?>
                            <option value="<?= $c ?>" <?= selected($incident['category'], $c) ?>><?= e(label($c)) ?></option>
                        <?php endforeach; ?>
                    </select>
                    <button type="submit" class="secondary">Save</button>
                </form>
                <p class="small muted">Corrections are used to retrain the model.</p>
            </div>
        <?php endif; ?>

        <?php if (Auth::is('volunteer') && in_array($incident['status'], ['verified', 'assigned', 'on_the_way'])): ?>
            <div class="panel">
                <h3>On the ground?</h3>
                <form method="post" action="<?= url('/incidents/' . $incident['id'] . '/ground') ?>">
                    <?= Csrf::field() ?>
                    <div class="field">
                        <input type="text" name="note" maxlength="255" placeholder="What did you see? (optional)" aria-label="Note">
                    </div>
                    <div class="button-row">
                        <button type="submit" name="result" value="confirmed">I confirm this</button>
                        <button type="submit" name="result" value="not_found" class="danger">Could not find it</button>
                    </div>
                </form>
            </div>
        <?php endif; ?>

        <div class="panel">
            <h3>Trust score <?= trust_badge($incident['trust_score']) ?></h3>
            <table class="signals">
                <tr><td>Starting score</td><td class="right">50</td></tr>
                <?php foreach ($signals as $s): ?>
                    <tr>
                        <td><?= e($s['reason']) ?></td>
                        <td class="right <?= $s['points'] >= 0 ? 'plus' : 'minus' ?>"><?= $s['points'] > 0 ? '+' : '' ?><?= (int)$s['points'] ?></td>
                    </tr>
                <?php endforeach; ?>
            </table>
            <p class="small muted">A low score only means "check first". Nothing is deleted automatically.</p>
        </div>

        <div class="panel">
            <h3>History</h3>
            <ul class="timeline">
                <?php foreach ($history as $h): ?>
                    <li>
                        <?= e(label($h['to_status'])) ?>
                        <span class="muted small">· <?= e(date('j M, H:i', strtotime($h['changed_at']))) ?><?= $h['user_name'] ? ' · ' . e($h['user_name']) : '' ?></span>
                        <?php if ($h['note']): ?><div class="small muted"><?= e($h['note']) ?></div><?php endif; ?>
                    </li>
                <?php endforeach; ?>
            </ul>
        </div>
    </aside>
</div>
