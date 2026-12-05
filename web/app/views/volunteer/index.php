<?php
$title = 'My tasks';
$mySkills = array_filter(explode(',', $profile['skills'] ?? ''));
?>
<div class="page-head">
    <div>
        <h1>My tasks</h1>
        <p><?= $team ? 'Team: ' . e($team['name']) : 'You are not in a team yet. A coordinator adds you to one.' ?></p>
    </div>
    <a class="button secondary" href="<?= url('/incidents') ?>">Verified incidents</a>
</div>

<div class="detail-grid">
    <div>
        <?php if (!$tasks): ?>
            <div class="empty">No open tasks for your team.</div>
        <?php else: ?>
            <div class="table-wrap">
                <table>
                    <thead><tr><th>Incident</th><th>Urgency</th><th>Place</th><th>Status</th><th></th></tr></thead>
                    <tbody>
                    <?php foreach ($tasks as $t): ?>
                        <tr>
                            <td class="summary-cell">
                                <a href="<?= url('/incidents/' . $t['id']) ?>"><?= e(mb_strimwidth($t['summary'], 0, 90, '...')) ?></a>
                                <div class="small muted">Needs: <?= needs_text($t['needs']) ?></div>
                            </td>
                            <td><?= urgency_badge($t['urgency']) ?></td>
                            <td><?= e($t['place_name'] ?? 'Unknown') ?></td>
                            <td><?= status_badge($t['status']) ?></td>
                            <td class="right">
                                <form method="post" action="<?= url('/volunteer/tasks/' . $t['id']) ?>" class="button-row">
                                    <?= Csrf::field() ?>
                                    <?php if ($t['status'] === 'assigned'): ?>
                                        <button type="submit" name="status" value="on_the_way" class="secondary">On the way</button>
                                    <?php endif; ?>
                                    <button type="submit" name="status" value="resolved">Resolved</button>
                                </form>
                            </td>
                        </tr>
                    <?php endforeach; ?>
                    </tbody>
                </table>
            </div>
        <?php endif; ?>
    </div>

    <aside>
        <div class="panel">
            <h3>My profile</h3>
            <form method="post" action="<?= url('/volunteer/profile') ?>">
                <?= Csrf::field() ?>
                <div class="field">
                    <label>Skills</label>
                    <div class="checks">
                        <?php foreach (Volunteer::SKILLS as $skill): ?>
                            <label><input type="checkbox" name="skills[]" value="<?= $skill ?>" <?= in_array($skill, $mySkills) ? 'checked' : '' ?>> <?= e(ucfirst($skill)) ?></label>
                        <?php endforeach; ?>
                    </div>
                </div>
                <div class="field">
                    <label for="district">District</label>
                    <select id="district" name="district">
                        <option value="">Choose</option>
                        <?php foreach ($districts as $d): ?>
                            <option value="<?= e($d) ?>" <?= selected($profile['district'] ?? '', $d) ?>><?= e($d) ?></option>
                        <?php endforeach; ?>
                    </select>
                </div>
                <div class="field checks">
                    <label><input type="checkbox" name="available" <?= ($profile['available'] ?? 1) ? 'checked' : '' ?>> Available now</label>
                </div>
                <button type="submit" class="secondary">Save profile</button>
            </form>
        </div>
    </aside>
</div>
