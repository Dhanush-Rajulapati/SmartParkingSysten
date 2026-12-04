import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/* ===================== CUSTOM EXCEPTIONS ===================== */

class InvalidVehicleException extends Exception {
    public InvalidVehicleException(String message) {
        super(message);
    }
}
 
class ParkingFullException extends Exception {
    public ParkingFullException(String message) {
        super(message);
    }
}

class VehicleNotFoundException extends Exception {
    public VehicleNotFoundException(String message) {
        super(message);
    }
}

/* ===================== ABSTRACTION + ENCAPSULATION ===================== */

abstract class Vehicle {
    private final String licensePlate;   // Encapsulation: private fields
    private final String ownerName;
    private LocalDateTime entryTime;
    private int slotNumber;

    public Vehicle(String licensePlate, String ownerName) throws InvalidVehicleException {
        if (licensePlate == null || !licensePlate.matches("^[A-Z]{2}[0-9]{1,2}[A-Z]{1,3}[0-9]{4}$")) {
            throw new InvalidVehicleException(
                "Invalid license plate '" + licensePlate + "'. Expected format like AP39AB1234.");
        }
        if (ownerName == null || ownerName.trim().isEmpty()) {
            throw new InvalidVehicleException("Owner name cannot be empty.");
        }
        this.licensePlate = licensePlate;
        this.ownerName = ownerName.trim();
    }

    // Getters / setters
    public String getLicensePlate() { return licensePlate; }
    public String getOwnerName()    { return ownerName; }
    public LocalDateTime getEntryTime() { return entryTime; }
    public int getSlotNumber()      { return slotNumber; }

    public void setEntryTime(LocalDateTime entryTime) { this.entryTime = entryTime; }
    public void setSlotNumber(int slotNumber)         { this.slotNumber = slotNumber; }

    // Abstract methods - each child must provide its own behaviour
    public abstract String getType();
    public abstract double getRatePerHour();

    /** Polymorphic fee calculation - overridden by Truck for a surcharge. */
    public double calculateFee(long hours) {
        return hours * getRatePerHour();
    }

    @Override
    public String toString() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm");
        return String.format("%-6s | %-12s | %-15s | Slot %-3d | Entry: %s",
                getType(), licensePlate, ownerName, slotNumber,
                entryTime == null ? "-" : entryTime.format(f));
    }
}

/* ===================== INHERITANCE + METHOD OVERRIDING ===================== */

class Car extends Vehicle {
    public Car(String plate, String owner) throws InvalidVehicleException {
        super(plate, owner);
    }
    @Override public String getType()        { return "Car"; }
    @Override public double getRatePerHour() { return 25.0; }
}

class Bike extends Vehicle {
    public Bike(String plate, String owner) throws InvalidVehicleException {
        super(plate, owner);
    }
    @Override public String getType()        { return "Bike"; }
    @Override public double getRatePerHour() { return 10.0; }
}

class Truck extends Vehicle {
    private static final double HEAVY_VEHICLE_SURCHARGE = 50.0;

    public Truck(String plate, String owner) throws InvalidVehicleException {
        super(plate, owner);
    }
    @Override public String getType()        { return "Truck"; }
    @Override public double getRatePerHour() { return 40.0; }

    // Method overriding: trucks pay a flat surcharge on top of the hourly fee
    @Override
    public double calculateFee(long hours) {
        return super.calculateFee(hours) + HEAVY_VEHICLE_SURCHARGE;
    }
}

/* ===================== PARKING LOT (Collections Framework) ===================== */

class ParkingLot {
    private final int capacity;
    private final TreeSet<Integer> freeSlots = new TreeSet<>();          // ordered free slots
    private final Map<String, Vehicle> parkedVehicles = new LinkedHashMap<>(); // plate -> vehicle
    private double totalRevenue = 0;

    public ParkingLot(int capacity) {
        this.capacity = capacity;
        for (int i = 1; i <= capacity; i++) freeSlots.add(i);
    }

    public Vehicle parkVehicle(Vehicle v) throws ParkingFullException, InvalidVehicleException {
        if (parkedVehicles.containsKey(v.getLicensePlate())) {
            throw new InvalidVehicleException(
                "Vehicle " + v.getLicensePlate() + " is already parked.");
        }
        if (freeSlots.isEmpty()) {
            throw new ParkingFullException("Parking is full! No slots available.");
        }
        int slot = freeSlots.pollFirst();   // nearest free slot
        v.setSlotNumber(slot);
        v.setEntryTime(LocalDateTime.now());
        parkedVehicles.put(v.getLicensePlate(), v);
        return v;
    }

    /**
     * Removes a vehicle and returns the receipt amount.
     * @param hoursOverride if > 0, uses this many hours (useful for demo/testing);
     *                      otherwise the actual parked duration is used (min 1 hour).
     */
    public double removeVehicle(String plate, long hoursOverride) throws VehicleNotFoundException {
        Vehicle v = parkedVehicles.get(plate);
        if (v == null) {
            throw new VehicleNotFoundException("No vehicle with plate " + plate + " is parked here.");
        }
        long hours;
        if (hoursOverride > 0) {
            hours = hoursOverride;
        } else {
            long minutes = Duration.between(v.getEntryTime(), LocalDateTime.now()).toMinutes();
            hours = Math.max(1, (long) Math.ceil(minutes / 60.0));
        }
        double fee = v.calculateFee(hours);   // Polymorphism in action

        parkedVehicles.remove(plate);
        freeSlots.add(v.getSlotNumber());
        totalRevenue += fee;

        System.out.println("\n------------- PARKING RECEIPT -------------");
        System.out.println("Vehicle Type : " + v.getType());
        System.out.println("License Plate: " + v.getLicensePlate());
        System.out.println("Owner        : " + v.getOwnerName());
        System.out.println("Slot Freed   : " + v.getSlotNumber());
        System.out.println("Hours Billed : " + hours);
        System.out.printf ("Rate / Hour  : Rs. %.2f%n", v.getRatePerHour());
        System.out.printf ("Total Fee    : Rs. %.2f%n", fee);
        System.out.println("-------------------------------------------");
        return fee;
    }

    public void displayAvailableSlots() {
        System.out.println("\nTotal Slots     : " + capacity);
        System.out.println("Occupied Slots  : " + parkedVehicles.size());
        System.out.println("Available Slots : " + freeSlots.size());
        System.out.println("Free slot numbers: " + (freeSlots.isEmpty() ? "None" : freeSlots));
    }

    public void displayParkedVehicles() {
        if (parkedVehicles.isEmpty()) {
            System.out.println("\nNo vehicles are currently parked.");
            return;
        }
        System.out.println("\n=========== PARKED VEHICLES ===========");
        for (Vehicle v : parkedVehicles.values()) {
            System.out.println(v);
        }
    }

    public void displayRates() {
        System.out.println("\n=========== PARKING RATES ===========");
        System.out.println("Bike  : Rs. 10 / hour");
        System.out.println("Car   : Rs. 20 / hour");
        System.out.println("Truck : Rs. 40 / hour + Rs. 50 heavy-vehicle surcharge");
        System.out.println("(Minimum billing: 1 hour)");
    }

    public void displayRevenue() {
        System.out.printf("%nTotal revenue collected: Rs. %.2f%n", totalRevenue);
    }
}

/* ===================== MAIN APPLICATION ===================== */

public class SmartParkingSystem {

    private static final Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {
        System.out.println("=====================================");
        System.out.println("   SMART PARKING MANAGEMENT SYSTEM   ");
        System.out.println("=====================================");

        int capacity = readInt("Enter total number of parking slots: ", 1, 1000);
        ParkingLot lot = new ParkingLot(capacity);

        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt("Enter your choice: ", 1, 8);
            switch (choice) {
                case 1: handlePark(lot);            break;
                case 2: handleRemove(lot);          break;
                case 3: lot.displayAvailableSlots(); break;
                case 4: lot.displayParkedVehicles(); break;
                case 5: lot.displayRates();         break;
                case 6: lot.displayRevenue();       break;
                case 7: demo(lot);                  break;
                case 8:
                    System.out.println("\nThank you for using Smart Parking System. Goodbye!");
                    running = false;
                    break;
            }
        }
        sc.close();
    }

    private static void printMenu() {
        System.out.println("\n------------- MAIN MENU -------------");
        System.out.println("1. Register & Park a Vehicle");
        System.out.println("2. Remove Vehicle & Pay Fee");
        System.out.println("3. View Available Slots");
        System.out.println("4. View Parked Vehicles");
        System.out.println("5. View Parking Rates");
        System.out.println("6. View Total Revenue");
        System.out.println("7. Load Demo Vehicles");
        System.out.println("8. Exit");
    }

    private static void handlePark(ParkingLot lot) {
        try {
            System.out.println("\nVehicle type: 1) Car  2) Bike  3) Truck");
            int type = readInt("Select type: ", 1, 3);

            System.out.print("Enter license plate (e.g. AP39AB1234): ");
            String plate = sc.nextLine().trim().toUpperCase();
            System.out.print("Enter owner name: ");
            String owner = sc.nextLine();

            Vehicle v;
            switch (type) {
                case 1:  v = new Car(plate, owner);   break;
                case 2:  v = new Bike(plate, owner);  break;
                default: v = new Truck(plate, owner); break;
            }

            lot.parkVehicle(v);
            System.out.println("\n✔ " + v.getType() + " " + v.getLicensePlate()
                    + " parked successfully at slot " + v.getSlotNumber() + ".");
        } catch (InvalidVehicleException | ParkingFullException e) {
            System.out.println("\n✘ Error: " + e.getMessage());
        }
    }

    private static void handleRemove(ParkingLot lot) {
        try {
            System.out.print("\nEnter license plate of vehicle to remove: ");
            String plate = sc.nextLine().trim().toUpperCase();
            long hours = readInt("Hours parked (enter 0 to use actual time): ", 0, 720);
            lot.removeVehicle(plate, hours);
        } catch (VehicleNotFoundException e) {
            System.out.println("\n✘ Error: " + e.getMessage());
        }
    }

    private static void demo(ParkingLot lot) {
        String[][] data = {
            {"Car",   "AP39AB1234", "Ravi Kumar"},
            {"Bike",  "AP16CD5678", "Sneha Reddy"},
            {"Truck", "TS09XY4321", "Venkat Rao"}
        };
        for (String[] d : data) {
            try {
                Vehicle v;
                switch (d[0]) {
                    case "Car":  v = new Car(d[1], d[2]);  break;
                    case "Bike": v = new Bike(d[1], d[2]); break;
                    default:     v = new Truck(d[1], d[2]); break;
                }
                lot.parkVehicle(v);
                System.out.println("Demo: parked " + v.getType() + " " + v.getLicensePlate());
            } catch (InvalidVehicleException | ParkingFullException e) {
                System.out.println("Demo skipped: " + e.getMessage());
            }
        }
    }

    /** Reads an integer within [min, max], re-prompting on bad input. */
    private static int readInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String line = sc.nextLine().trim();
            try {
                int n = Integer.parseInt(line);
                if (n >= min && n <= max) return n;
                System.out.println("Please enter a number between " + min + " and " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter a number.");
            }
        }
    }
}
