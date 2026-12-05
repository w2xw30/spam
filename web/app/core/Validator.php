<?php
// Simple form validation. Collects error messages for each rule that fails.
class Validator
{
    private $data;
    private $errors = [];

    public function __construct($data)
    {
        $this->data = $data;
    }

    private function value($field)
    {
        return trim((string)($this->data[$field] ?? ''));
    }

    public function required($field, $label)
    {
        if ($this->value($field) === '') {
            $this->errors[] = "$label is required.";
        }
        return $this;
    }

    public function email($field)
    {
        if ($this->value($field) !== '' && !filter_var($this->value($field), FILTER_VALIDATE_EMAIL)) {
            $this->errors[] = 'Enter a valid email address.';
        }
        return $this;
    }

    public function minLength($field, $label, $min)
    {
        if (mb_strlen($this->value($field)) < $min) {
            $this->errors[] = "$label must be at least $min characters.";
        }
        return $this;
    }

    public function maxLength($field, $label, $max)
    {
        if (mb_strlen($this->value($field)) > $max) {
            $this->errors[] = "$label must be at most $max characters.";
        }
        return $this;
    }

    public function phone($field)
    {
        $value = $this->value($field);
        if ($value !== '' && !preg_match('/^\+?[0-9]{7,15}$/', $value)) {
            $this->errors[] = 'Enter a valid phone number (digits only).';
        }
        return $this;
    }

    public function in($field, $label, $allowed)
    {
        if (!in_array($this->value($field), $allowed, true)) {
            $this->errors[] = "Choose a valid $label.";
        }
        return $this;
    }

    public function errors()
    {
        return $this->errors;
    }

    public function fails()
    {
        return count($this->errors) > 0;
    }
}
