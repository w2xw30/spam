<?php
class VolunteerController extends Controller
{
    public function index()
    {
        $profile = Volunteer::profile(Auth::id());
        $team = Volunteer::team(Auth::id());
        $tasks = $team ? Volunteer::tasks($team['id']) : [];
        $districts = Place::districts();
        $this->view('volunteer/index', compact('profile', 'team', 'tasks', 'districts'));
    }

    public function saveProfile()
    {
        $skills = array_values(array_intersect($_POST['skills'] ?? [], Volunteer::SKILLS));
        $district = in_array($_POST['district'] ?? '', Place::districts()) ? $_POST['district'] : null;
        Volunteer::saveProfile(Auth::id(), $skills, $district, isset($_POST['available']));
        flash('success', 'Profile saved.');
        redirect('/volunteer');
    }

    // team member marks a task as on the way / resolved
    public function taskStatus($incidentId)
    {
        $team = Volunteer::team(Auth::id());
        $taskIds = $team ? array_column(Volunteer::tasks($team['id']), 'id') : [];
        if (!in_array($incidentId, $taskIds)) {
            flash('error', 'This task is not assigned to your team.');
            redirect('/volunteer');
        }

        $to = $_POST['status'] ?? '';
        $incident = Incident::find($incidentId);
        $error = Incident::changeStatus($incidentId, $to, Auth::id(), 'Updated by team ' . $team['name'], $incident['version']);
        if ($error) {
            flash('error', $error);
        } else {
            if ($to === 'resolved') {
                Database::query('UPDATE assignments SET completed_at = NOW() WHERE incident_id = ? AND team_id = ? AND completed_at IS NULL',
                    [$incidentId, $team['id']]);
            }
            flash('success', 'Task updated.');
        }
        redirect('/volunteer');
    }
}
