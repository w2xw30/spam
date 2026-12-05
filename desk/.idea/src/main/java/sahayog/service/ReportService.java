package sahayog.service;

import sahayog.model.Incident;

import java.util.List;

/** Situation report: a table of districts x categories, stored in a 2D array. */
public class ReportService {

    public static final String[] CATEGORIES = {"request", "people_affected", "damage", "help_offered", "not_actionable"};

    public static final String[] DISTRICTS = {
            "Achham", "Arghakhanchi", "Baglung", "Baitadi", "Bajhang", "Bajura", "Banke", "Bara", "Bardiya", "Bhaktapur",
            "Bhojpur", "Chitwan", "Dadeldhura", "Dailekh", "Dang", "Darchula", "Dhading", "Dhankuta", "Dhanusa", "Dolakha",
            "Dolpa", "Doti", "Gorkha", "Gulmi", "Humla", "Ilam", "Jajarkot", "Jhapa", "Jumla", "Kailali", "Kalikot",
            "Kanchanpur", "Kapilbastu", "Kaski", "Kathmandu", "Kavrepalanchok", "Khotang", "Lalitpur", "Lamjung",
            "Mahottari", "Makwanpur", "Manag", "Morang", "Mugu", "Mustang", "Myagdi", "Nawalparasi", "Nuwakot",
            "Okhaldhunga", "Palpa", "Panchthar", "Parbat", "Parsa", "Pyuthan", "Ramechhap", "Rasuwa", "Rautahat",
            "Rolpa", "Rukum", "Rupandehi", "Salyan", "Sankhuwasabha", "Saptari", "Sarlahi", "Sindhuli", "Sindhupalchowk",
            "Siraha", "Solukhumbu", "Sunsari", "Surkhet", "Syangja", "Tanahun", "Taplejung", "Terathum", "Udayapur"
    };

    /** matrix[district][category] = number of incidents. Unknown places are counted in the last row. */
    public int[][] buildMatrix(List<Incident> incidents) {
        int[][] matrix = new int[DISTRICTS.length + 1][CATEGORIES.length];
        for (Incident i : incidents) {
            int row = i.hasLocation() ? indexOf(DISTRICTS, i.getDistrict()) : -1;
            if (row < 0) row = DISTRICTS.length;
            int col = indexOf(CATEGORIES, i.getCategory());
            if (col >= 0) {
                matrix[row][col]++;
            }
        }
        return matrix;
    }

    public static String districtName(int row) {
        return row < DISTRICTS.length ? DISTRICTS[row] : "Unknown place";
    }

    public static int rowTotal(int[] row) {
        int total = 0;
        for (int n : row) total += n;
        return total;
    }

    private static int indexOf(String[] array, String value) {
        for (int k = 0; k < array.length; k++) {
            if (array[k].equalsIgnoreCase(value)) return k;
        }
        return -1;
    }
}
