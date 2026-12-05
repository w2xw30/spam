<?php
class AdminController extends Controller
{
    public function users()
    {
        $users = User::all();
        $organisations = Organisation::all();
        $this->view('admin/users', compact('users', 'organisations'));
    }

    public function updateUser($id)
    {
        if ($id === Auth::id()) {
            flash('error', 'You cannot change your own account here.');
            redirect('/admin');
        }
        $role = in_array($_POST['role'] ?? '', User::ROLES) ? $_POST['role'] : 'reporter';
        User::update($id, $role, isset($_POST['is_active']) ? 1 : 0, (int)($_POST['organisation_id'] ?? 0));
        Audit::log('user_updated', 'user', $id);
        flash('success', 'User updated.');
        redirect('/admin');
    }

    public function organisations()
    {
        $organisations = Organisation::all();
        $this->view('admin/organisations', compact('organisations'));
    }

    public function createOrganisation()
    {
        $v = new Validator($_POST);
        $v->required('name', 'Name')->maxLength('name', 'Name', 150)->in('type', 'type', ['ngo', 'club', 'ward']);
        if ($v->fails()) {
            $this->back($v->errors(), '/admin/organisations');
        }
        Organisation::create(trim($_POST['name']), $_POST['type'], trim($_POST['contact'] ?? ''));
        Audit::log('organisation_created');
        flash('success', 'Organisation added.');
        redirect('/admin/organisations');
    }

    public function verifyOrganisation($id)
    {
        Organisation::setVerified($id, ($_POST['verified'] ?? '0') === '1');
        Audit::log('organisation_verified', 'organisation', $id);
        redirect('/admin/organisations');
    }

    public function zones()
    {
        $zones = Zone::all();
        $districts = Place::districts();
        $this->view('admin/zones', compact('zones', 'districts'));
    }

    public function createZone()
    {
        $v = new Validator($_POST);
        $v->required('name', 'Name')->maxLength('name', 'Name', 150)
          ->in('disaster_type', 'disaster type', ['flood', 'landslide', 'earthquake', 'fire', 'other'])
          ->in('district', 'district', Place::districts())
          ->required('active_from', 'Start date');
        if ($v->fails()) {
            $this->back($v->errors(), '/admin/zones');
        }
        Zone::create(trim($_POST['name']), $_POST['disaster_type'], $_POST['district'], $_POST['active_from'], Auth::id());
        Audit::log('zone_created');
        flash('success', 'Disaster zone added. New reports from ' . $_POST['district'] . ' get a higher trust score.');
        redirect('/admin/zones');
    }

    public function endZone($id)
    {
        Zone::end($id);
        Audit::log('zone_ended', 'zone', $id);
        redirect('/admin/zones');
    }

    public function messages()
    {
        $messages = Message::recent(100);
        $this->view('admin/messages', compact('messages'));
    }

    // moderation: hide a message (it is never deleted)
    public function toggleMessage($id)
    {
        $hide = ($_POST['hidden'] ?? '0') === '1';
        Message::setHidden($id, $hide);
        Audit::log($hide ? 'message_hidden' : 'message_shown', 'message', $id);
        redirect('/admin/messages');
    }

    public function feedback()
    {
        $rows = Database::fetchAll(
            'SELECT f.*, m.raw_text, u.name AS coordinator FROM label_feedback f
             JOIN messages m ON m.id = f.message_id LEFT JOIN users u ON u.id = f.coordinator_id
             ORDER BY f.created_at DESC LIMIT 200'
        );
        $this->view('admin/feedback', compact('rows'));
    }

    // download for ai/src/retrain_from_feedback.py
    public function feedbackCsv()
    {
        $rows = Database::fetchAll(
            'SELECT f.message_id, m.raw_text, f.old_category, f.new_category, f.verdict, f.created_at
             FROM label_feedback f JOIN messages m ON m.id = f.message_id ORDER BY f.id'
        );
        header('Content-Type: text/csv');
        header('Content-Disposition: attachment; filename="feedback_export.csv"');
        $out = fopen('php://output', 'w');
        fputcsv($out, ['message_id', 'raw_text', 'old_category', 'new_category', 'verdict', 'created_at']);
        foreach ($rows as $row) {
            fputcsv($out, $row);
        }
        fclose($out);
        Audit::log('feedback_exported');
    }

    public function audit()
    {
        $entries = Audit::recent(200);
        $this->view('admin/audit', compact('entries'));
    }
}
