import java.util.ArrayList;
import java.util.Collections;

public class SampleJava {
    public static int tambah(int a, int b) {
        return a + b;
    }

    public static void main(String[] args) {
        ArrayList<String> buah = new ArrayList<>();
        buah.add("Mangga");
        buah.add("Apel");
        buah.add("Jeruk");
        Collections.sort(buah);
        System.out.println("Terurut: " + buah);
        System.out.println("Tambah: " + tambah(10, 25));

        for (String b : buah) {
            System.out.println("Buah: " + b);
        }

        try {
            int n = Integer.parseInt("42");
            System.out.println("Angka: " + n);
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}
