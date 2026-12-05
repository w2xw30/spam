<?php
class MapController extends Controller
{
    public function index()
    {
        $detailed = Auth::isResponder();
        $this->view('map', compact('detailed'));
    }
}
