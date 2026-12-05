<?php
// Safe photo upload: check type and size, random file name, stored outside the public folder,
// read EXIF (date) and then remove it by re-saving the image.
class PhotoService
{
    const ALLOWED = ['image/jpeg' => 'jpg', 'image/png' => 'png', 'image/webp' => 'webp'];
    const MAX_WIDTH = 1280;

    // returns [result, error]
    public static function save($file)
    {
        if (!$file || $file['error'] === UPLOAD_ERR_NO_FILE) {
            return [null, null];
        }
        if ($file['error'] !== UPLOAD_ERR_OK) {
            return [null, 'The photo could not be uploaded.'];
        }
        if ($file['size'] > config('upload_max_bytes')) {
            return [null, 'The photo must be smaller than 3 MB.'];
        }

        // check the real file type, not the name the user gave it
        $mime = (new finfo(FILEINFO_MIME_TYPE))->file($file['tmp_name']);
        if (!isset(self::ALLOWED[$mime]) || !getimagesize($file['tmp_name'])) {
            return [null, 'Only JPG, PNG or WEBP photos are allowed.'];
        }

        $takenAt = null;
        if ($mime === 'image/jpeg' && function_exists('exif_read_data')) {
            $exif = @exif_read_data($file['tmp_name']);
            // EXIF dates look like "2026:12:01 10:20:30"
            $date = !empty($exif['DateTimeOriginal'])
                ? DateTime::createFromFormat('Y:m:d H:i:s', $exif['DateTimeOriginal']) : false;
            if ($date) {
                $takenAt = $date->format('Y-m-d H:i:s');
            }
        }

        $name = bin2hex(random_bytes(16)) . '.' . self::ALLOWED[$mime];
        $target = STORAGE_DIR . '/uploads/' . $name;

        if (extension_loaded('gd')) {
            self::resizeAndStrip($file['tmp_name'], $mime, $target);
            $hash = self::averageHash($target);
        } else {
            // without GD we can only store the file as it is
            move_uploaded_file($file['tmp_name'], $target);
            $hash = substr(md5_file($target), 0, 16);
        }

        return [['path' => $name, 'hash' => $hash, 'taken_at' => $takenAt], null];
    }

    private static function load($path, $mime)
    {
        return match ($mime) {
            'image/png' => imagecreatefrompng($path),
            'image/webp' => imagecreatefromwebp($path),
            default => imagecreatefromjpeg($path),
        };
    }

    // re-saving the image drops EXIF data (GPS, phone model) and makes big photos smaller
    private static function resizeAndStrip($source, $mime, $target)
    {
        $image = self::load($source, $mime);
        $width = imagesx($image);
        if ($width > self::MAX_WIDTH) {
            $image = imagescale($image, self::MAX_WIDTH);
        }
        match ($mime) {
            'image/png' => imagepng($image, $target, 6),
            'image/webp' => imagewebp($image, $target, 80),
            default => imagejpeg($image, $target, 82),
        };
        imagedestroy($image);
    }

    // average hash: shrink to 8x8 grey, each pixel brighter than average = 1.
    // Two copies of the same photo get the same hash even after resizing.
    private static function averageHash($path)
    {
        $mime = (new finfo(FILEINFO_MIME_TYPE))->file($path);
        $image = self::load($path, $mime);
        $small = imagecreatetruecolor(8, 8);
        imagecopyresampled($small, $image, 0, 0, 0, 0, 8, 8, imagesx($image), imagesy($image));

        $greys = [];
        for ($y = 0; $y < 8; $y++) {
            for ($x = 0; $x < 8; $x++) {
                $rgb = imagecolorat($small, $x, $y);
                $greys[] = (($rgb >> 16 & 255) + ($rgb >> 8 & 255) + ($rgb & 255)) / 3;
            }
        }
        $average = array_sum($greys) / 64;
        $bits = '';
        foreach ($greys as $g) {
            $bits .= $g > $average ? '1' : '0';
        }
        $hex = '';
        foreach (str_split($bits, 4) as $nibble) {
            $hex .= dechex(bindec($nibble));
        }
        return $hex;
    }
}
