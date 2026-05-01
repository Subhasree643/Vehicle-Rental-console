import java.util.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.io.*;

// ============== MODEL CLASSES ==============

class Vehicle {
    int vehicleId;
    String type;
    String category;
    String brand;
    String model;
    String regNo;
    double rentPerDay;
    boolean available;

    public Vehicle(int vehicleId, String type, String category, String brand,
                   String model, String regNo, double rentPerDay, boolean available) {
        this.vehicleId = vehicleId;
        this.type = type;
        this.category = category;
        this.brand = brand;
        this.model = model;
        this.regNo = regNo;
        this.rentPerDay = rentPerDay;
        this.available = available;
    }

    double calculateRentSelfDrive(int days) {
        return rentPerDay * days;
    }

    double calculateRentWithDriver(int hours, double km) {
        return (hours * 100) + (km * 15);
    }

    String getType() {
        return type + " - " + category;
    }

    String toTextLine() {
        return vehicleId + "|" + type + "|" + category + "|" + brand + "|" +
               model + "|" + regNo + "|" + rentPerDay + "|" + available;
    }

    static Vehicle fromTextLine(String line) {
        String[] parts = line.split("\\|");
        return new Vehicle(
            Integer.parseInt(parts[0]), parts[1], parts[2], parts[3],
            parts[4], parts[5], Double.parseDouble(parts[6]),
            Boolean.parseBoolean(parts[7])
        );
    }
}

class Customer {
    int customerId;
    String name;
    String username;
    String password;
    String phone;
    String address;
    boolean rented;
    int loyaltyPoints;

    public Customer(int customerId, String name, String username, String password,
                   String phone, String address, boolean rented, int loyaltyPoints) {
        this.customerId = customerId;
        this.name = name;
        this.username = username;
        this.password = password;
        this.phone = phone;
        this.address = address;
        this.rented = rented;
        this.loyaltyPoints = loyaltyPoints;
    }

    String toTextLine() {
        return customerId + "|" + name + "|" + username + "|" + password + "|" +
               phone + "|" + address + "|" + rented + "|" + loyaltyPoints;
    }

    static Customer fromTextLine(String line) {
        String[] parts = line.split("\\|");
        return new Customer(
            Integer.parseInt(parts[0]), parts[1], parts[2], parts[3],
            parts[4], parts[5], Boolean.parseBoolean(parts[6]),
            Integer.parseInt(parts[7])
        );
    }
}

class Driver {
    int driverId;
    String name;
    String username;
    String password;
    String licenseNumber;
    String phone;
    boolean available;
    double rating;
    int totalRatings;
    ArrayList<TripRequest> pendingRequests = new ArrayList<>();

    public Driver(int driverId, String name, String username, String password,
                  String licenseNumber, String phone, boolean available, double rating) {
        this.driverId = driverId;
        this.name = name;
        this.username = username;
        this.password = password;
        this.licenseNumber = licenseNumber;
        this.phone = phone;
        this.available = available;
        this.rating = rating;
        this.totalRatings = 0;
    }

    void addRating(double newRating) {
        if (totalRatings == 0) {
            rating = newRating;
        } else {
            rating = (rating * totalRatings + newRating) / (totalRatings + 1);
        }
        totalRatings++;
    }

    String toTextLine() {
        return driverId + "|" + name + "|" + username + "|" + password + "|" +
               licenseNumber + "|" + phone + "|" + available + "|" + rating + "|" + totalRatings;
    }

    static Driver fromTextLine(String line) {
        String[] parts = line.split("\\|");
        Driver d = new Driver(
            Integer.parseInt(parts[0]), parts[1], parts[2], parts[3],
            parts[4], parts[5], Boolean.parseBoolean(parts[6]),
            Double.parseDouble(parts[7])
        );
        if (parts.length > 8) {
            d.totalRatings = Integer.parseInt(parts[8]);
        }
        return d;
    }
}

class TripRequest {
    int requestId;
    Customer customer;
    Vehicle vehicle;
    String pickupLocation;
    String dropLocation;
    double distance;
    LocalDate pickupDate;
    LocalTime pickupTime;
    String status;
    Driver driver;
    LocalDateTime requestTime;
    LocalDateTime driverResponseTime;

    public TripRequest(int requestId, Customer customer, Vehicle vehicle, String pickupLocation,
                      String dropLocation, LocalDate pickupDate, LocalTime pickupTime, Driver driver) {
        this.requestId = requestId;
        this.customer = customer;
        this.vehicle = vehicle;
        this.pickupLocation = pickupLocation;
        this.dropLocation = dropLocation;
        this.pickupDate = pickupDate;
        this.pickupTime = pickupTime;
        this.driver = driver;
        this.requestTime = LocalDateTime.now();
        this.status = "PENDING";
        this.distance = 0;
    }

    boolean isResponseTimedOut() {
        if (driverResponseTime != null) return false;
        long minutes = ChronoUnit.MINUTES.between(requestTime, LocalDateTime.now());
        return minutes > 15;
    }

    String toTextLine() {
        return requestId + "|" + customer.customerId + "|" + vehicle.vehicleId + "|" +
               driver.driverId + "|" + pickupLocation + "|" + dropLocation + "|" +
               distance + "|" + pickupDate + "|" + pickupTime + "|" + status + "|" +
               requestTime + "|" + (driverResponseTime != null ? driverResponseTime : "NULL");
    }

    static TripRequest fromTextLine(String line, ArrayList<Customer> customers,
                                    HashMap<Integer, Vehicle> vehiclesMap,
                                    HashMap<Integer, Driver> driversMap) {
        String[] parts = line.split("\\|");
        int reqId = Integer.parseInt(parts[0]);
        int custId = Integer.parseInt(parts[1]);
        int vehId = Integer.parseInt(parts[2]);
        int driverId = Integer.parseInt(parts[3]);
        String pickup = parts[4];
        String drop = parts[5];
        double distance = parts.length > 6 ? Double.parseDouble(parts[6]) : 0;
        LocalDate date = LocalDate.parse(parts[7]);
        LocalTime time = LocalTime.parse(parts[8]);
        String status = parts[9];

        LocalDateTime requestTime = LocalDateTime.now();
        if (parts.length > 10 && !parts[10].equals("NULL")) {
            try { requestTime = LocalDateTime.parse(parts[10]); } catch (Exception e) { requestTime = LocalDateTime.now(); }
        }

        Customer customer = findCustomerById(customers, custId);
        Vehicle vehicle = vehiclesMap.get(vehId);
        Driver driver = driversMap.get(driverId);

        TripRequest req = new TripRequest(reqId, customer, vehicle, pickup, drop, date, time, driver);
        req.status = status;
        req.requestTime = requestTime;
        req.distance = distance;

        if (parts.length > 11 && !parts[11].equals("NULL")) {
            try { req.driverResponseTime = LocalDateTime.parse(parts[11]); } catch (Exception e) { req.driverResponseTime = null; }
        }

        return req;
    }

    private static Customer findCustomerById(ArrayList<Customer> customers, int id) {
        for (Customer c : customers) if (c.customerId == id) return c;
        return null;
    }
}

class Rental {
    int rentalId;
    Customer customer;
    Vehicle vehicle;
    LocalDateTime startTime;
    LocalDateTime endTime;
    LocalDate rentDate;
    LocalDate returnDate;
    LocalTime pickupTime;
    LocalTime dropTime;
    Driver driver;
    String pickupLocation;
    String dropLocation;
    double distance;
    double rentAmount;
    double originalRentAmount;
    int hours;
    int days;
    boolean active;
    String rentalType;
    String status;
    String paymentMode;
    boolean damage;
    double damageFee;
    int customerRating;
    LocalDateTime bookingTime;

    public Rental(int rentalId, Customer customer, Vehicle vehicle, Driver driver,
                  String pickupLocation, String dropLocation, String rentalType) {
        this.rentalId = rentalId;
        this.customer = customer;
        this.vehicle = vehicle;
        this.driver = driver;
        this.pickupLocation = pickupLocation;
        this.dropLocation = dropLocation;
        this.rentalType = rentalType;
        this.rentDate = LocalDate.now();
        this.bookingTime = LocalDateTime.now();
        this.active = true;

        if (rentalType.equals("SELF_DRIVE")) {
            this.status = "ACTIVE";
        } else {
            this.status = "ACCEPTED";
        }

        this.damage = false;
        this.damageFee = 0;
        this.customerRating = 0;
        this.hours = 0;
        this.days = 0;
        this.distance = 0;
        this.rentAmount = 0;
        this.originalRentAmount = 0;
        this.startTime = null;
        this.endTime = null;
        this.returnDate = null;
        this.pickupTime = null;
        this.dropTime = null;
        this.paymentMode = null;
    }

    void startTrip() {
        this.startTime = LocalDateTime.now();
        this.pickupTime = startTime.toLocalTime();
        this.status = "ONGOING";
    }

    void completeTrip(double distance, String dropLocation, boolean damage, String paymentMode) {
        this.endTime = LocalDateTime.now();
        this.returnDate = endTime.toLocalDate();
        this.dropTime = endTime.toLocalTime();
        this.distance = distance;
        this.dropLocation = dropLocation;
        this.paymentMode = paymentMode;
        this.damage = damage;

        if (this.startTime != null) {
            this.hours = (int) ChronoUnit.HOURS.between(startTime, endTime);
            if (this.hours == 0) this.hours = 1;
        }

        if (rentalType.equals("WITH_DRIVER") && this.startTime != null) {
            this.originalRentAmount = vehicle.calculateRentWithDriver(hours, distance);
            this.rentAmount = this.originalRentAmount;
        }

        if (damage) {
            this.damageFee = 2000;
            this.rentAmount += damageFee;
            this.originalRentAmount += damageFee;
        }

        this.status = "COMPLETED";
        this.active = false;
    }

    double calculateCancellationFee() {
        long minutesSinceBooking = ChronoUnit.MINUTES.between(bookingTime, LocalDateTime.now());

        if (status.equals("ONGOING")) {
            return 300.0;
        }

        if (minutesSinceBooking <= 2) {
            return 0.0;
        } else if (minutesSinceBooking <= 5) {
            return 50.0;
        } else {
            return 150.0;
        }
    }

    String toTextLine() {
        String driverId = (driver == null) ? "0" : String.valueOf(driver.driverId);
        String startTimeStr = (startTime == null) ? "NULL" : startTime.toString();
        String endTimeStr = (endTime == null) ? "NULL" : endTime.toString();
        String returnDateStr = (returnDate == null) ? "NULL" : returnDate.toString();
        String dropTimeStr = (dropTime == null) ? "NULL" : dropTime.toString();
        String paymentModeStr = (paymentMode == null) ? "NULL" : paymentMode;
        String pickupTimeStr = (pickupTime == null) ? "NULL" : pickupTime.toString();
        String dropLocationStr = (dropLocation == null) ? "NULL" : dropLocation;
        String bookingTimeStr = (bookingTime == null) ? "NULL" : bookingTime.toString();

        return rentalId + "|" + customer.customerId + "|" + vehicle.vehicleId + "|" +
               startTimeStr + "|" + endTimeStr + "|" + rentDate + "|" + returnDateStr + "|" +
               pickupTimeStr + "|" + dropTimeStr + "|" + driverId + "|" +
               pickupLocation + "|" + dropLocationStr + "|" +
               distance + "|" + rentAmount + "|" + hours + "|" + days + "|" + active + "|" +
               rentalType + "|" + status + "|" + paymentModeStr + "|" + damage + "|" +
               damageFee + "|" + customerRating + "|" + originalRentAmount + "|" + bookingTimeStr;
    }

    static Rental fromTextLine(String line, ArrayList<Customer> customers,
                               HashMap<Integer, Vehicle> vehiclesMap,
                               HashMap<Integer, Driver> driversMap) {
        String[] parts = line.split("\\|");

        int rentalId = Integer.parseInt(parts[0]);
        int custId = Integer.parseInt(parts[1]);
        int vehId = Integer.parseInt(parts[2]);

        LocalDateTime startTime = null;
        if (parts.length > 3 && !parts[3].equals("NULL")) {
            try { startTime = LocalDateTime.parse(parts[3]); } catch (Exception e) { startTime = null; }
        }

        LocalDateTime endTime = null;
        if (parts.length > 4 && !parts[4].equals("NULL")) {
            try { endTime = LocalDateTime.parse(parts[4]); } catch (Exception e) { endTime = null; }
        }

        LocalDate rentDate = LocalDate.parse(parts[5]);

        LocalDate returnDate = null;
        if (parts.length > 6 && !parts[6].equals("NULL")) {
            try { returnDate = LocalDate.parse(parts[6]); } catch (Exception e) { returnDate = null; }
        }

        LocalTime pickupTime = null;
        if (parts.length > 7 && !parts[7].equals("NULL")) {
            try { pickupTime = LocalTime.parse(parts[7]); } catch (Exception e) { pickupTime = null; }
        }

        LocalTime dropTime = null;
        if (parts.length > 8 && !parts[8].equals("NULL")) {
            try { dropTime = LocalTime.parse(parts[8]); } catch (Exception e) { dropTime = null; }
        }

        int driverId = Integer.parseInt(parts[9]);
        String pickup = parts[10];
        String drop = parts.length > 11 ? (parts[11].equals("NULL") ? null : parts[11]) : null;
        double distance = parts.length > 12 ? Double.parseDouble(parts[12]) : 0;
        double amount = parts.length > 13 ? Double.parseDouble(parts[13]) : 0;
        int hours = parts.length > 14 ? Integer.parseInt(parts[14]) : 0;
        int days = parts.length > 15 ? Integer.parseInt(parts[15]) : 0;
        boolean active = parts.length > 16 ? Boolean.parseBoolean(parts[16]) : true;
        String rentalType = parts.length > 17 ? parts[17] : "SELF_DRIVE";
        String status = parts.length > 18 ? parts[18] : "ACTIVE";
        String paymentMode = parts.length > 19 ? (parts[19].equals("NULL") ? null : parts[19]) : null;
        boolean damage = parts.length > 20 ? Boolean.parseBoolean(parts[20]) : false;
        double damageFee = parts.length > 21 ? Double.parseDouble(parts[21]) : 0;
        int customerRating = parts.length > 22 ? Integer.parseInt(parts[22]) : 0;
        double originalRentAmount = parts.length > 23 ? Double.parseDouble(parts[23]) : amount;

        LocalDateTime bookingTime = LocalDateTime.now();
        if (parts.length > 24 && !parts[24].equals("NULL")) {
            try { bookingTime = LocalDateTime.parse(parts[24]); } catch (Exception e) { bookingTime = LocalDateTime.now(); }
        }

        Customer customer = findCustomerById(customers, custId);
        Vehicle vehicle = vehiclesMap.get(vehId);
        Driver driver = (driverId == 0) ? null : driversMap.get(driverId);

        Rental rental = new Rental(rentalId, customer, vehicle, driver, pickup, drop, rentalType);
        rental.startTime = startTime;
        rental.endTime = endTime;
        rental.rentDate = rentDate;
        rental.returnDate = returnDate;
        rental.pickupTime = pickupTime;
        rental.dropTime = dropTime;
        rental.distance = distance;
        rental.rentAmount = amount;
        rental.hours = hours;
        rental.days = days;
        rental.active = active;
        rental.status = status;
        rental.paymentMode = paymentMode;
        rental.damage = damage;
        rental.damageFee = damageFee;
        rental.customerRating = customerRating;
        rental.originalRentAmount = originalRentAmount;
        rental.bookingTime = bookingTime;

        return rental;
    }

    private static Customer findCustomerById(ArrayList<Customer> customers, int id) {
        for (Customer c : customers) if (c.customerId == id) return c;
        return null;
    }
}

// ============== FILE MANAGER CLASS ==============

class FileManager {
    private static final String DATA_DIR = "data/";

    static {
        File directory = new File(DATA_DIR);
        if (!directory.exists()) {
            directory.mkdirs();
        }
    }

    public static List<String> readFromFile(String filename) {
        List<String> lines = new ArrayList<>();
        File file = new File(DATA_DIR + filename);
        if (!file.exists()) return lines;
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.trim().isEmpty()) lines.add(line);
            }
        } catch (IOException e) {
            System.out.println("Error reading " + filename + ": " + e.getMessage());
        }
        return lines;
    }

    public static void overwriteFile(String filename, List<String> lines) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(DATA_DIR + filename))) {
            for (String line : lines) {
                writer.write(line);
                writer.newLine();
            }
        } catch (IOException e) {
            System.out.println("Error writing to " + filename + ": " + e.getMessage());
        }
    }

    public static void appendLine(String filename, String line) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(DATA_DIR + filename, true))) {
            writer.write(line);
            writer.newLine();
        } catch (IOException e) {
            System.out.println("Error appending to " + filename + ": " + e.getMessage());
        }
    }
}

// ============== REPORT GENERATOR ==============

class ReportGenerator {
    private static final DateTimeFormatter timeFormat = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter dateTimeFormat = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    static void generateCustomerReport(ArrayList<Customer> customers) {
        List<String> report = new ArrayList<>();
        report.add("=".repeat(100));
        report.add("CUSTOMER DETAILS REPORT");
        report.add("=".repeat(100));
        report.add(String.format("%-5s | %-20s | %-15s | %-15s | %-30s | %-10s | %-8s",
                  "ID", "Name", "Username", "Phone", "Address", "Rented", "Points"));
        report.add("-".repeat(100));
        for (Customer c : customers) {
            report.add(String.format("%-5d | %-20s | %-15s | %-15s | %-30s | %-6s | %-8d",
                      c.customerId,
                      c.name.length() > 20 ? c.name.substring(0, 17) + "..." : c.name,
                      c.username, c.phone,
                      c.address.length() > 30 ? c.address.substring(0, 27) + "..." : c.address,
                      c.rented ? "YES" : "NO", c.loyaltyPoints));
        }
        report.add("=".repeat(100));
        report.add("Generated on: " + LocalDate.now() + " " + LocalTime.now().format(timeFormat));
        report.add("=".repeat(100));
        FileManager.overwriteFile("customer_report.txt", report);
        System.out.println("Customer report saved to data/customer_report.txt");
    }

    static void generateDriverReport(ArrayList<Driver> drivers) {
        List<String> report = new ArrayList<>();
        report.add("=".repeat(100));
        report.add("DRIVER DETAILS REPORT");
        report.add("=".repeat(100));
        report.add(String.format("%-5s | %-20s | %-15s | %-15s | %-15s | %-10s | %-6s",
                  "ID", "Name", "Username", "License", "Phone", "Available", "Rating"));
        report.add("-".repeat(100));
        for (Driver d : drivers) {
            report.add(String.format("%-5d | %-20s | %-15s | %-15s | %-15s | %-10s | %.2f",
                      d.driverId,
                      d.name.length() > 20 ? d.name.substring(0, 17) + "..." : d.name,
                      d.username, d.licenseNumber, d.phone,
                      d.available ? "YES" : "NO", d.rating));
        }
        report.add("=".repeat(100));
        report.add("Generated on: " + LocalDate.now() + " " + LocalTime.now().format(timeFormat));
        report.add("=".repeat(100));
        FileManager.overwriteFile("driver_report.txt", report);
        System.out.println("Driver report saved to data/driver_report.txt");
    }

    static void generateVehicleReport(ArrayList<Vehicle> vehicles) {
        List<String> report = new ArrayList<>();
        report.add("=".repeat(120));
        report.add("VEHICLE DETAILS REPORT");
        report.add("=".repeat(120));
        report.add(String.format("%-5s | %-8s | %-10s | %-15s | %-15s | %-12s | %-10s | %-6s",
                  "ID", "Type", "Category", "Brand", "Model", "Reg No.", "Rent/Day", "Avail"));
        report.add("-".repeat(120));
        for (Vehicle v : vehicles) {
            report.add(String.format("%-5d | %-8s | %-10s | %-15s | %-15s | %-12s | Rs.%-7.0f | %-6s",
                      v.vehicleId, v.type, v.category,
                      v.brand.length() > 15 ? v.brand.substring(0, 12) + "..." : v.brand,
                      v.model.length() > 15 ? v.model.substring(0, 12) + "..." : v.model,
                      v.regNo, v.rentPerDay, v.available ? "YES" : "NO"));
        }
        report.add("=".repeat(120));
        report.add("Generated on: " + LocalDate.now() + " " + LocalTime.now().format(timeFormat));
        report.add("=".repeat(120));
        FileManager.overwriteFile("vehicle_report.txt", report);
        System.out.println("Vehicle report saved to data/vehicle_report.txt");
    }

    static void generateRentalReport(ArrayList<Rental> rentals,
                                     HashMap<Integer, Customer> customersById,
                                     HashMap<Integer, Vehicle> vehiclesById,
                                     HashMap<Integer, Driver> driversById) {
        List<String> report = new ArrayList<>();
        report.add("=".repeat(160));
        report.add("RENTAL DETAILS REPORT");
        report.add("=".repeat(160));
        if (rentals.isEmpty()) {
            report.add("No rentals found.");
        } else {
            report.add(String.format("%-5s | %-10s | %-8s | %-12s | %-20s | %-8s | %-8s | %-20s | %-20s | %-10s | %-6s | %-10s",
                      "RID", "Customer", "Vehicle", "Driver", "Start/Return", "Hrs/Days", "Dist",
                      "Pickup", "Drop", "Amount", "Rating", "Status"));
            report.add("-".repeat(160));
            for (Rental r : rentals) {
                Customer c = customersById.get(r.customer.customerId);
                String custName = (c != null) ? (c.name.length() > 10 ? c.name.substring(0, 7) + "..." : c.name) : "Unknown";
                String driverName = (r.driver != null) ? r.driver.name : "Self";
                String vehicleName = r.vehicle.brand + " " + r.vehicle.model;
                vehicleName = vehicleName.length() > 8 ? vehicleName.substring(0, 5) + "..." : vehicleName;
                
                if (r.rentalType.equals("SELF_DRIVE")) {
                    String returnStr = (r.returnDate != null) ? r.returnDate.toString() : "Active";
                    report.add(String.format("%-5d | %-10s | %-8s | %-12s | %-20s | %-8d | %-8s | %-20s | %-20s | Rs.%-7.0f | %-6d | %-10s",
                              r.rentalId, custName, vehicleName, driverName,
                              r.rentDate + " to " + returnStr, r.days, "-", "-", "-",
                              r.rentAmount, r.customerRating, r.status));
                } else {
                    String startStr = r.startTime != null ? r.startTime.format(dateTimeFormat) : "Not started";
                    String endStr = r.endTime != null ? r.endTime.format(dateTimeFormat) : "Not ended";
                    report.add(String.format("%-5d | %-10s | %-8s | %-12s | %-20s | %-8d | %-8.1f | %-20s | %-20s | Rs.%-7.0f | %-6d | %-10s",
                              r.rentalId, custName, vehicleName, driverName,
                              startStr + " to " + endStr, r.hours, r.distance,
                              r.pickupLocation.length() > 20 ? r.pickupLocation.substring(0, 17) + "..." : r.pickupLocation,
                              r.dropLocation != null ? (r.dropLocation.length() > 20 ? r.dropLocation.substring(0, 17) + "..." : r.dropLocation) : "N/A",
                              r.rentAmount, r.customerRating, r.status));
                }
            }
        }
        report.add("=".repeat(160));
        report.add("Generated on: " + LocalDate.now() + " " + LocalTime.now().format(timeFormat));
        report.add("=".repeat(160));
        FileManager.overwriteFile("rental_report.txt", report);
        System.out.println("Rental report saved to data/rental_report.txt");
    }

    static void generateRequestReport(ArrayList<TripRequest> requests,
                                      HashMap<Integer, Customer> customersById,
                                      HashMap<Integer, Vehicle> vehiclesById,
                                      HashMap<Integer, Driver> driversById) {
        List<String> report = new ArrayList<>();
        report.add("=".repeat(140));
        report.add("TRIP REQUEST DETAILS REPORT");
        report.add("=".repeat(140));
        report.add(String.format("%-5s | %-10s | %-10s | %-10s | %-20s | %-20s | %-12s | %-8s | %-10s",
                  "ReqID", "Customer", "Vehicle", "Driver", "Pickup", "Drop", "Date", "Time", "Status"));
        report.add("-".repeat(140));
        for (TripRequest req : requests) {
            report.add(String.format("%-5d | %-10s | %-10d | %-10s | %-20s | %-20s | %-12s | %-8s | %-10s",
                      req.requestId,
                      req.customer.name.length() > 10 ? req.customer.name.substring(0, 7) + "..." : req.customer.name,
                      req.vehicle.vehicleId,
                      req.driver.name.length() > 10 ? req.driver.name.substring(0, 7) + "..." : req.driver.name,
                      req.pickupLocation.length() > 20 ? req.pickupLocation.substring(0, 17) + "..." : req.pickupLocation,
                      req.dropLocation.length() > 20 ? req.dropLocation.substring(0, 17) + "..." : req.dropLocation,
                      req.pickupDate, req.pickupTime.format(timeFormat), req.status));
        }
        report.add("=".repeat(140));
        report.add("Generated on: " + LocalDate.now() + " " + LocalTime.now().format(timeFormat));
        report.add("=".repeat(140));
        FileManager.overwriteFile("request_report.txt", report);
        System.out.println("Request report saved to data/request_report.txt");
    }
}

// ============== MAIN CLASS ==============

public class VehicleRentalSystem {

    static Scanner sc = new Scanner(System.in);
    static DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");
    static DateTimeFormatter dateTimeFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    static ArrayList<Customer> customers = new ArrayList<>();
    static ArrayList<Driver> drivers = new ArrayList<>();
    static ArrayList<Vehicle> vehicles = new ArrayList<>();
    static ArrayList<Rental> allRentals = new ArrayList<>();
    static ArrayList<TripRequest> allRequests = new ArrayList<>();

    static HashMap<String, Customer> customerLogin = new HashMap<>();
    static HashMap<String, Driver> driverLogin = new HashMap<>();
    static HashMap<Integer, Vehicle> vehiclesById = new HashMap<>();
    static HashMap<Integer, Driver> driversById = new HashMap<>();
    static HashMap<Integer, Customer> customersById = new HashMap<>();

    static Queue<Driver> availableDriversQueue = new LinkedList<>();

    static int nextCustomerId = 101, nextDriverId = 201, nextRentalId = 1, nextRequestId = 1001;

    static final String ADMIN_USERNAME = "admin";
    static final String ADMIN_PASSWORD = "admin123";

    static final String CUSTOMER_FILE = "customers.txt";
    static final String DRIVER_FILE = "drivers.txt";
    static final String VEHICLE_FILE = "vehicles.txt";
    static final String RENTAL_FILE = "rentals.txt";
    static final String REQUEST_FILE = "requests.txt";

    public static void main(String[] args) {
        loadAllData();

        if (customers.isEmpty() && drivers.isEmpty() && vehicles.isEmpty()) {
            initializeSampleData();
            saveAllData();
        }

        startTimeoutChecker();

        while (true) {
            System.out.println("\n===== VEHICLE RENTAL SYSTEM =====");
            System.out.println("Login as:");
            System.out.println("1. Admin");
            System.out.println("2. Driver");
            System.out.println("3. Customer");
            System.out.println("4. Exit");
            System.out.print("Enter choice: ");
            int choice = sc.nextInt();
            sc.nextLine();

            switch (choice) {
                case 1 -> adminLogin();
                case 2 -> driverRegisterOrLogin();
                case 3 -> customerRegisterOrLogin();
                case 4 -> {
                    saveAllData();
                    System.out.println("Data saved. Goodbye!");
                    System.exit(0);
                }
                default -> System.out.println("Invalid choice!");
            }
        }
    }

    static void initializeSampleData() {
        vehicles.add(new Vehicle(501, "Car", "SUV", "Toyota", "Fortuner", "KA01AB1234", 5000, true));
        vehicles.add(new Vehicle(502, "Car", "Sedan", "Honda", "City", "KA02CD5678", 3000, true));
        vehicles.add(new Vehicle(503, "Bike", "Sports", "Yamaha", "R15", "KA03EF9012", 1500, true));
        vehicles.add(new Vehicle(504, "Bike", "Cruiser", "Royal Enfield", "Classic 350", "KA04GH3456", 2000, true));
        vehicles.add(new Vehicle(505, "Car", "Mini", "Maruti", "Swift", "KA05IJ7890", 2500, true));

        for (Vehicle v : vehicles) vehiclesById.put(v.vehicleId, v);

        drivers.add(new Driver(201, "John Driver", "john123", "pass123", "DL123456", "9876543210", true, 4.5));
        drivers.add(new Driver(202, "Mike Driver", "mike123", "pass123", "DL789012", "9876543211", true, 4.8));
        drivers.add(new Driver(203, "Sarah Driver", "sarah123", "pass123", "DL345678", "9876543212", true, 4.2));

        for (Driver d : drivers) {
            driverLogin.put(d.username, d);
            driversById.put(d.driverId, d);
            if (d.available) availableDriversQueue.add(d);
        }

        customers.add(new Customer(101, "Alice Customer", "alice", "pass123", "9876543213", "Bangalore", false, 100));
        customers.add(new Customer(102, "Bob Customer", "bob", "pass123", "9876543214", "Mumbai", false, 50));

        for (Customer c : customers) {
            customerLogin.put(c.username, c);
            customersById.put(c.customerId, c);
        }
    }

    static void startTimeoutChecker() {
        Timer timer = new Timer(true);
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                checkRequestTimeouts();
            }
        }, 0, 60000);
    }

    static void checkRequestTimeouts() {
        boolean updated = false;
        for (TripRequest req : allRequests) {
            if (req.status.equals("PENDING") && req.isResponseTimedOut()) {
                req.status = "EXPIRED";
                req.vehicle.available = true;
                req.driver.available = true;
                if (!availableDriversQueue.contains(req.driver)) {
                    availableDriversQueue.add(req.driver);
                }
                updated = true;
                System.out.println("\nRequest " + req.requestId + " expired - No response from driver within 15 minutes");
            }
        }
        if (updated) {
            updateRequestFile();
            updateDriverFile();
        }
    }

    static void loadAllData() {
        List<String> customerLines = FileManager.readFromFile(CUSTOMER_FILE);
        for (String line : customerLines) {
            Customer c = Customer.fromTextLine(line);
            customers.add(c);
            customerLogin.put(c.username, c);
            customersById.put(c.customerId, c);
            if (c.customerId >= nextCustomerId) nextCustomerId = c.customerId + 1;
        }

        List<String> driverLines = FileManager.readFromFile(DRIVER_FILE);
        for (String line : driverLines) {
            Driver d = Driver.fromTextLine(line);
            drivers.add(d);
            driverLogin.put(d.username, d);
            driversById.put(d.driverId, d);
            if (d.available) availableDriversQueue.add(d);
            if (d.driverId >= nextDriverId) nextDriverId = d.driverId + 1;
        }

        List<String> vehicleLines = FileManager.readFromFile(VEHICLE_FILE);
        for (String line : vehicleLines) {
            Vehicle v = Vehicle.fromTextLine(line);
            vehicles.add(v);
            vehiclesById.put(v.vehicleId, v);
        }

        List<String> rentalLines = FileManager.readFromFile(RENTAL_FILE);
        for (String line : rentalLines) {
            Rental r = Rental.fromTextLine(line, customers, vehiclesById, driversById);
            allRentals.add(r);
            if (r.rentalId >= nextRentalId) nextRentalId = r.rentalId + 1;
        }

        List<String> requestLines = FileManager.readFromFile(REQUEST_FILE);
        for (String line : requestLines) {
            TripRequest req = TripRequest.fromTextLine(line, customers, vehiclesById, driversById);
            allRequests.add(req);
            if (req.status.equals("PENDING")) {
                Driver d = driversById.get(req.driver.driverId);
                if (d != null) d.pendingRequests.add(req);
            }
            if (req.requestId >= nextRequestId) nextRequestId = req.requestId + 1;
        }

        System.out.println("Data loaded: " + customers.size() + " customers, " +
                          drivers.size() + " drivers, " + vehicles.size() + " vehicles, " +
                          allRentals.size() + " rentals, " + allRequests.size() + " requests");
    }

    static void saveAllData() {
        List<String> customerLines = new ArrayList<>();
        for (Customer c : customers) customerLines.add(c.toTextLine());
        FileManager.overwriteFile(CUSTOMER_FILE, customerLines);

        List<String> driverLines = new ArrayList<>();
        for (Driver d : drivers) driverLines.add(d.toTextLine());
        FileManager.overwriteFile(DRIVER_FILE, driverLines);

        List<String> vehicleLines = new ArrayList<>();
        for (Vehicle v : vehicles) vehicleLines.add(v.toTextLine());
        FileManager.overwriteFile(VEHICLE_FILE, vehicleLines);

        List<String> rentalLines = new ArrayList<>();
        for (Rental r : allRentals) rentalLines.add(r.toTextLine());
        FileManager.overwriteFile(RENTAL_FILE, rentalLines);

        List<String> requestLines = new ArrayList<>();
        for (TripRequest req : allRequests) requestLines.add(req.toTextLine());
        FileManager.overwriteFile(REQUEST_FILE, requestLines);

        generateAllReports();
        System.out.println("All data saved successfully!");
    }

    static void generateAllReports() {
        ReportGenerator.generateCustomerReport(customers);
        ReportGenerator.generateDriverReport(drivers);
        ReportGenerator.generateVehicleReport(vehicles);
        ReportGenerator.generateRentalReport(allRentals, customersById, vehiclesById, driversById);
        ReportGenerator.generateRequestReport(allRequests, customersById, vehiclesById, driversById);
    }

    // ============== HELPER METHODS ==============
    
    // Check if driver is available at specific date and time
    static boolean isDriverAvailableAtTime(Driver driver, LocalDate date, LocalTime time) {
        if (!driver.available) return false;
        
        // Check existing ACCEPTED or ONGOING rentals
        for (Rental r : allRentals) {
            if (r.driver != null && r.driver.driverId == driver.driverId) {
                if (r.status.equals("ACCEPTED") || r.status.equals("ONGOING")) {
                    if (r.rentDate != null && r.rentDate.equals(date)) {
                        LocalTime tripStart = r.pickupTime;
                        LocalTime tripEnd = tripStart.plusHours(2);
                        if (time.isBefore(tripEnd) && time.plusHours(2).isAfter(tripStart)) {
                            return false;
                        }
                    }
                }
            }
        }
        
        // Check pending accepted requests
        for (TripRequest req : allRequests) {
            if (req.driver != null && req.driver.driverId == driver.driverId) {
                if (req.status.equals("ACCEPTED")) {
                    if (req.pickupDate != null && req.pickupDate.equals(date)) {
                        LocalTime reqStart = req.pickupTime;
                        LocalTime reqEnd = reqStart.plusHours(2);
                        if (time.isBefore(reqEnd) && time.plusHours(2).isAfter(reqStart)) {
                            return false;
                        }
                    }
                }
            }
        }
        
        return true;
    }
    
    // Show available drivers for specific date and time
    static void showAvailableDriversForDateTime(LocalDate date, LocalTime time) {
        System.out.println("\n--- AVAILABLE DRIVERS FOR " + date + " at " + time.format(timeFormatter) + " ---");
        System.out.println("+-------+-----------------+-----------------+---------------+--------+");
        System.out.println("| ID    | Name            | License No.     | Phone         | Rating |");
        System.out.println("+-------+-----------------+-----------------+---------------+--------+");
        
        boolean found = false;
        for (Driver d : drivers) {
            if (d.available && isDriverAvailableAtTime(d, date, time)) {
                System.out.printf("| %-5d | %-15s | %-15s | %-13s | %.2f |\n",
                    d.driverId, d.name, d.licenseNumber, d.phone, d.rating);
                found = true;
            }
        }
        System.out.println("+-------+-----------------+-----------------+---------------+--------+");
        
        if (!found) {
            System.out.println("No drivers available at this time. Please choose a different time.");
        }
    }
    
    // Get available drivers list for random assignment
    static ArrayList<Driver> getAvailableDriversAtTime(LocalDate date, LocalTime time) {
        ArrayList<Driver> available = new ArrayList<>();
        for (Driver d : drivers) {
            if (d.available && isDriverAvailableAtTime(d, date, time)) {
                available.add(d);
            }
        }
        return available;
    }
    
    // Generate invoice and save to invoices.txt
    static void generateInvoice(Rental r, double finalAmount, String paymentMode, 
                                 double gst, int pointsUsed, double subtotal, double discount) {
        List<String> invoiceLines = new ArrayList<>();
        
        invoiceLines.add("\n" + "=".repeat(80));
        invoiceLines.add("INVOICE #" + String.format("%03d", r.rentalId));
        invoiceLines.add("=".repeat(80));
        invoiceLines.add("Invoice ID: INV-" + r.rentalId);
        invoiceLines.add("Date: " + LocalDateTime.now().format(dateTimeFormat));
        invoiceLines.add("Customer: " + r.customer.name + " (ID: " + r.customer.customerId + ")");
        invoiceLines.add("Vehicle: " + r.vehicle.brand + " " + r.vehicle.model);
        invoiceLines.add("Trip Type: " + (r.rentalType.equals("SELF_DRIVE") ? "Self Drive" : "With Driver"));
        invoiceLines.add("-".repeat(80));
        invoiceLines.add("TRIP DETAILS:");
        
        if (r.rentalType.equals("WITH_DRIVER")) {
            invoiceLines.add("  Pickup: " + r.pickupLocation);
            invoiceLines.add("  Drop: " + r.dropLocation);
            invoiceLines.add("  Distance: " + r.distance + " km");
            invoiceLines.add("  Duration: " + r.hours + " hours");
        } else {
            invoiceLines.add("  Days: " + r.days + " days");
        }
        
        invoiceLines.add("-".repeat(80));
        invoiceLines.add("FARE BREAKDOWN:");
        
        if (r.rentalType.equals("WITH_DRIVER")) {
            double baseFare = 100;
            double distanceFare = r.distance * 15;
            double timeFare = r.hours * 100;
            invoiceLines.add(String.format("  Base Fare:                 Rs.%.2f", baseFare));
            invoiceLines.add(String.format("  Distance Fare (15/km):     Rs.%.2f", distanceFare));
            invoiceLines.add(String.format("  Time Fare (100/hour):      Rs.%.2f", timeFare));
            invoiceLines.add(String.format("  Subtotal:                  Rs.%.2f", subtotal));
        } else {
            invoiceLines.add(String.format("  Rent per day:              Rs.%.2f", r.vehicle.rentPerDay));
            invoiceLines.add(String.format("  Total Days:                %d", r.days));
            invoiceLines.add(String.format("  Subtotal:                  Rs.%.2f", subtotal));
        }
        
        if (discount > 0) {
            invoiceLines.add(String.format("  Loyalty Points Used:       -Rs.%.2f", discount));
        }
        if (r.damageFee > 0) {
            invoiceLines.add(String.format("  Damage Fee:                Rs.%.2f", r.damageFee));
        }
        invoiceLines.add(String.format("  GST (5%):                  Rs.%.2f", gst));
        invoiceLines.add("-".repeat(80));
        invoiceLines.add(String.format("  TOTAL AMOUNT:               Rs.%.2f", finalAmount));
        invoiceLines.add("-".repeat(80));
        invoiceLines.add("Payment Mode: " + paymentMode);
        invoiceLines.add("Payment Status: PAID");
        invoiceLines.add("=".repeat(80));
        invoiceLines.add("");
        
        FileManager.appendLine("invoices.txt", String.join("\n", invoiceLines));
        System.out.println("Invoice saved to data/invoices.txt");
        System.out.println("(Email sent to: " + r.customer.name + "@example.com - Simulated)");
    }
    
    // Admin: View full details of customer or driver
    static void adminViewFullDetails() {
        System.out.println("\n--- VIEW FULL DETAILS ---");
        System.out.println("1. Customer Details");
        System.out.println("2. Driver Details");
        System.out.print("Enter choice: ");
        int ch = sc.nextInt();
        sc.nextLine();
        
        if (ch == 1) {
            System.out.print("Enter Customer ID: ");
            int custId = sc.nextInt();
            sc.nextLine();
            Customer c = findCustomer(custId);
            if (c == null) {
                System.out.println("Customer not found!");
                return;
            }
            
            System.out.println("\n" + "=".repeat(80));
            System.out.println("CUSTOMER FULL DETAILS");
            System.out.println("=".repeat(80));
            System.out.println("ID: " + c.customerId);
            System.out.println("Name: " + c.name);
            System.out.println("Username: " + c.username);
            System.out.println("Phone: " + c.phone);
            System.out.println("Address: " + c.address);
            System.out.println("Loyalty Points: " + c.loyaltyPoints);
            System.out.println("Currently Rented: " + (c.rented ? "Yes" : "No"));
            
            System.out.println("\n--- TRIP HISTORY ---");
            double totalSpent = 0;
            int tripCount = 0;
            System.out.println("+-----------+-----------------+---------------------+------------+---------------------+----------+");
            System.out.println("| Rental ID | Vehicle         | Date                | Amount     | Type                | Status   |");
            System.out.println("+-----------+-----------------+---------------------+------------+---------------------+----------+");
            for (Rental r : allRentals) {
                if (r.customer.customerId == c.customerId) {
                    String vehicleInfo = r.vehicle.brand + " " + r.vehicle.model;
                    String type = r.rentalType.equals("SELF_DRIVE") ? "Self Drive" : "With Driver";
                    System.out.printf("| %-9d | %-15s | %-19s | Rs.%-7.0f | %-19s | %-10s |\n",
                        r.rentalId,
                        vehicleInfo.length() > 15 ? vehicleInfo.substring(0, 12) + "..." : vehicleInfo,
                        r.rentDate, r.rentAmount, type, r.status);
                    totalSpent += r.rentAmount;
                    tripCount++;
                }
            }
            System.out.println("+-----------+-----------------+---------------------+------------+---------------------+----------+");
            System.out.println("\nTotal Trips: " + tripCount);
            System.out.println("Total Spent: Rs." + totalSpent);
            System.out.println("Average per Trip: Rs." + (tripCount > 0 ? totalSpent / tripCount : 0));
            
        } else if (ch == 2) {
            System.out.print("Enter Driver ID: ");
            int driverId = sc.nextInt();
            sc.nextLine();
            Driver d = findDriver(driverId);
            if (d == null) {
                System.out.println("Driver not found!");
                return;
            }
            
            System.out.println("\n" + "=".repeat(80));
            System.out.println("DRIVER FULL DETAILS");
            System.out.println("=".repeat(80));
            System.out.println("ID: " + d.driverId);
            System.out.println("Name: " + d.name);
            System.out.println("Username: " + d.username);
            System.out.println("Phone: " + d.phone);
            System.out.println("License: " + d.licenseNumber);
            System.out.println("Rating: " + d.rating);
            System.out.println("Total Ratings: " + d.totalRatings);
            System.out.println("Currently Available: " + (d.available ? "Yes" : "No"));
            
            System.out.println("\n--- TRIP HISTORY ---");
            double totalEarnings = 0;
            int tripCount = 0;
            double totalHours = 0;
            double totalKm = 0;
            System.out.println("+-----------+-----------------+---------------------+------------+----------+----------+---------------------+");
            System.out.println("| Rental ID | Customer        | Date                | Hours      | Distance | Amount   | Status              |");
            System.out.println("+-----------+-----------------+---------------------+------------+----------+----------+---------------------+");
            for (Rental r : allRentals) {
                if (r.driver != null && r.driver.driverId == d.driverId) {
                    String customerName = r.customer.name;
                    System.out.printf("| %-9d | %-15s | %-19s | %-10d | %-8.1f | Rs.%-6.0f | %-19s |\n",
                        r.rentalId,
                        customerName.length() > 15 ? customerName.substring(0, 12) + "..." : customerName,
                        r.rentDate, r.hours, r.distance, r.rentAmount, r.status);
                    if (r.status.equals("COMPLETED")) {
                        totalEarnings += (r.hours * 50) + (r.distance * 8);
                        totalHours += r.hours;
                        totalKm += r.distance;
                        tripCount++;
                    }
                }
            }
            System.out.println("+-----------+-----------------+---------------------+------------+----------+----------+---------------------+");
            System.out.println("\nTotal Trips: " + tripCount);
            System.out.println("Total Hours Driven: " + totalHours);
            System.out.println("Total KM Covered: " + totalKm);
            System.out.println("Total Earnings: Rs." + totalEarnings);
            System.out.println("Average per Trip: Rs." + (tripCount > 0 ? totalEarnings / tripCount : 0));
            System.out.println("Average Rating: " + d.rating);
        }
    }
    
    // Customer: View trip history with filters
    static void customerTripHistory(Customer c) {
        System.out.println("\n--- TRIP HISTORY ---");
        System.out.println("1. Last 7 days");
        System.out.println("2. This month");
        System.out.println("3. Custom range");
        System.out.print("Enter choice: ");
        int ch = sc.nextInt();
        sc.nextLine();
        
        LocalDate startDate = null;
        LocalDate endDate = LocalDate.now();
        
        if (ch == 1) {
            startDate = LocalDate.now().minusDays(7);
        } else if (ch == 2) {
            startDate = LocalDate.now().withDayOfMonth(1);
        } else if (ch == 3) {
            System.out.print("Enter start date (yyyy-mm-dd): ");
            startDate = LocalDate.parse(sc.nextLine());
            System.out.print("Enter end date (yyyy-mm-dd): ");
            endDate = LocalDate.parse(sc.nextLine());
        } else {
            System.out.println("Invalid choice!");
            return;
        }
        
        System.out.println("\n--- TRIPS FROM " + startDate + " to " + endDate + " ---");
        System.out.println("+-----------+-----------------+---------------------+------------+---------------------+----------+");
        System.out.println("| Rental ID | Vehicle         | Date                | Amount     | Type                | Status   |");
        System.out.println("+-----------+-----------------+---------------------+------------+---------------------+----------+");
        
        double totalAmount = 0;
        int tripCount = 0;
        for (Rental r : allRentals) {
            if (r.customer.customerId == c.customerId && !r.rentDate.isBefore(startDate) && !r.rentDate.isAfter(endDate)) {
                String vehicleInfo = r.vehicle.brand + " " + r.vehicle.model;
                String type = r.rentalType.equals("SELF_DRIVE") ? "Self Drive" : "With Driver";
                System.out.printf("| %-9d | %-15s | %-19s | Rs.%-7.0f | %-19s | %-10s |\n",
                    r.rentalId,
                    vehicleInfo.length() > 15 ? vehicleInfo.substring(0, 12) + "..." : vehicleInfo,
                    r.rentDate, r.rentAmount, type, r.status);
                totalAmount += r.rentAmount;
                tripCount++;
            }
        }
        System.out.println("+-----------+-----------------+---------------------+------------+---------------------+----------+");
        System.out.println("\nTotal Trips: " + tripCount);
        System.out.println("Total Amount: Rs." + totalAmount);
        System.out.println("Average per Trip: Rs." + (tripCount > 0 ? totalAmount / tripCount : 0));
    }
    
    // Driver: View performance analytics
    static void driverPerformanceAnalytics(Driver d) {
        System.out.println("\n--- PERFORMANCE ANALYTICS ---");
        
        int totalTrips = 0;
        double totalEarnings = 0;
        double totalHours = 0;
        double totalKm = 0;
        Map<LocalDate, Integer> tripsPerDay = new HashMap<>();
        
        for (Rental r : allRentals) {
            if (r.driver != null && r.driver.driverId == d.driverId && r.status.equals("COMPLETED")) {
                totalTrips++;
                totalEarnings += (r.hours * 50) + (r.distance * 8);
                totalHours += r.hours;
                totalKm += r.distance;
                tripsPerDay.put(r.rentDate, tripsPerDay.getOrDefault(r.rentDate, 0) + 1);
            }
        }
        
        System.out.println("\n--- SUMMARY ---");
        System.out.println("Total Trips: " + totalTrips);
        System.out.println("Total Earnings: Rs." + totalEarnings);
        System.out.println("Total Hours Driven: " + totalHours);
        System.out.println("Total KM Covered: " + totalKm);
        System.out.println("Average per Trip: Rs." + (totalTrips > 0 ? totalEarnings / totalTrips : 0));
        System.out.println("Average per Hour: Rs." + (totalHours > 0 ? totalEarnings / totalHours : 0));
        System.out.println("Average per KM: Rs." + (totalKm > 0 ? totalEarnings / totalKm : 0));
        System.out.println("Current Rating: " + d.rating + " (" + d.totalRatings + " ratings)");
        
        System.out.println("\n--- TRIPS PER DAY ---");
        System.out.println("+---------------------+----------+");
        System.out.println("| Date                | Trips    |");
        System.out.println("+---------------------+----------+");
        for (Map.Entry<LocalDate, Integer> entry : tripsPerDay.entrySet()) {
            System.out.printf("| %-19s | %-8d |\n", entry.getKey(), entry.getValue());
        }
        System.out.println("+---------------------+----------+");
    }

    // ============== ADMIN METHODS ==============

    static void adminLogin() {
        int attempts = 0;
        while (attempts < 3) {
            System.out.print("Enter Admin Username: ");
            String username = sc.nextLine();
            System.out.print("Enter Admin Password: ");
            String password = sc.nextLine();
            if (username.equals(ADMIN_USERNAME) && password.equals(ADMIN_PASSWORD)) {
                adminMenu();
                return;
            } else {
                attempts++;
                System.out.println("Invalid credentials! Attempt " + attempts + "/3");
            }
        }
        System.out.println("Too many failed attempts. Admin blocked.");
    }

    static void adminMenu() {
        while (true) {
            System.out.println("\n--- ADMIN MENU ---");
            System.out.println("1. Add Vehicle");
            System.out.println("2. Show Available Vehicles");
            System.out.println("3. Show Rented Vehicles");
            System.out.println("4. Show Available Drivers");
            System.out.println("5. Show Rented Customers");
            System.out.println("6. Show All Trip Requests");
            System.out.println("7. Revenue Dashboard");
            System.out.println("8. Generate Reports");
            System.out.println("9. View Full Details (Customer/Driver)");
            System.out.println("10. Logout");
            System.out.print("Enter choice: ");
            int ch = sc.nextInt();
            sc.nextLine();

            switch (ch) {
                case 1 -> addVehicle();
                case 2 -> showAvailableVehicles();
                case 3 -> showRentedVehicles();
                case 4 -> showAvailableDrivers();
                case 5 -> showRentedCustomers();
                case 6 -> showAllTripRequests();
                case 7 -> revenueDashboard();
                case 8 -> {
                    generateAllReports();
                    System.out.println("All reports generated in data folder!");
                }
                case 9 -> adminViewFullDetails();
                case 10 -> {
                    saveAllData();
                    return;
                }
                default -> System.out.println("Invalid choice!");
            }
        }
    }

    static void addVehicle() {
        System.out.println("\n--- ADD VEHICLE ---");
        System.out.print("Enter Vehicle Type (Car/Bike): ");
        String type = sc.nextLine();
        while (!type.equalsIgnoreCase("Car") && !type.equalsIgnoreCase("Bike")) {
            System.out.print("Invalid type! Please enter either 'Car' or 'Bike': ");
            type = sc.nextLine();
        }
        System.out.print("Enter Vehicle Brand: ");
        String brand = sc.nextLine();
        System.out.print("Enter Vehicle Model: ");
        String model = sc.nextLine();
        if (type.equalsIgnoreCase("Car")) {
            System.out.print("Enter Vehicle Category (SUV/Sedan/Mini/Luxury): ");
        } else {
            System.out.print("Enter Vehicle Category (Sports/Cruiser/Scooter): ");
        }
        String category = sc.nextLine();
        System.out.print("Enter Registration Number: ");
        String regNo = sc.nextLine();
        System.out.print("Enter Rent Per Day: ");
        double rentPerDay = sc.nextDouble();
        sc.nextLine();

        int newId = 500 + vehicles.size() + 1;
        Vehicle v = new Vehicle(newId, type, category, brand, model, regNo, rentPerDay, true);
        vehicles.add(v);
        vehiclesById.put(v.vehicleId, v);
        FileManager.appendLine(VEHICLE_FILE, v.toTextLine());

        System.out.println("\nVehicle added successfully! Vehicle ID: " + newId);
        System.out.println("---Vehicle Details---");
        System.out.println("Type: " + type + "\nCategory: " + category + "\nBrand: " + brand + "\nModel: " + model);
    }

    static void showAvailableVehicles() {
        System.out.println("\n--- AVAILABLE VEHICLES ---");
        System.out.println("+-----+----------+----------+-----------------+-----------------+--------------+------------+");
        System.out.println("| ID  | Type     | Category | Brand           | Model           | Registration | Rent/Day   |");
        System.out.println("+-----+----------+----------+-----------------+-----------------+--------------+------------+");
        boolean found = false;
        for (Vehicle v : vehicles) {
            if (v.available) {
                System.out.printf("| %-3d | %-8s | %-8s | %-15s | %-15s | %-12s | Rs.%-6.0f |\n",
                    v.vehicleId, v.type, v.category, v.brand, v.model, v.regNo, v.rentPerDay);
                found = true;
            }
        }
        System.out.println("+-----+----------+----------+-----------------+-----------------+--------------+------------+");
        if (!found) System.out.println("No vehicles available.");
    }

    static void showRentedVehicles() {
        System.out.println("\n--- RENTED VEHICLES ---");
        System.out.println("+-----+----------+----------+-----------------+-----------------+--------------+");
        System.out.println("| ID  | Type     | Category | Brand           | Model           | Registration |");
        System.out.println("+-----+----------+----------+-----------------+-----------------+--------------+");
        boolean found = false;
        for (Vehicle v : vehicles) {
            if (!v.available) {
                System.out.printf("| %-3d | %-8s | %-8s | %-15s | %-15s | %-12s |\n",
                    v.vehicleId, v.type, v.category, v.brand, v.model, v.regNo);
                found = true;
            }
        }
        System.out.println("+-----+----------+----------+-----------------+-----------------+--------------+");
        if (!found) System.out.println("No vehicles are currently rented.");
    }

    static void showAvailableDrivers() {
        System.out.println("\n--- AVAILABLE DRIVERS (Currently) ---");
        System.out.println("+-------+-----------------+-----------------+---------------+--------+");
        System.out.println("| ID    | Name            | License No.     | Phone         | Rating |");
        System.out.println("+-------+-----------------+-----------------+---------------+--------+");
        boolean found = false;
        for (Driver d : drivers) {
            if (d.available) {
                System.out.printf("| %-5d | %-15s | %-15s | %-13s | %.2f |\n",
                    d.driverId, d.name, d.licenseNumber, d.phone, d.rating);
                found = true;
            }
        }
        System.out.println("+-------+-----------------+-----------------+---------------+--------+");
        if (!found) System.out.println("No drivers available.");
    }

    static void showRentedCustomers() {
        System.out.println("\n--- CUSTOMERS WITH ACTIVE RENTALS ---");
        System.out.println("+-------+-----------------+-----------------+---------------------+");
        System.out.println("| ID    | Name            | Phone           | Address             |");
        System.out.println("+-------+-----------------+-----------------+---------------------+");
        boolean found = false;
        for (Customer c : customers) {
            if (c.rented) {
                System.out.printf("| %-5d | %-15s | %-15s | %-19s |\n",
                    c.customerId, c.name, c.phone,
                    c.address.length() > 19 ? c.address.substring(0, 16) + "..." : c.address);
                found = true;
            }
        }
        System.out.println("+-------+-----------------+-----------------+---------------------+");
        if (!found) System.out.println("No customers with active rentals.");
    }

    static void showAllTripRequests() {
        System.out.println("\n--- ALL TRIP REQUESTS ---");
        System.out.println("+-----------+-----------------+-----------------+---------------------+---------------------+");
        System.out.println("| RequestID | Customer        | Driver          | Pickup              | Status              |");
        System.out.println("+-----------+-----------------+-----------------+---------------------+---------------------+");
        boolean found = false;
        for (TripRequest req : allRequests) {
            System.out.printf("| %-9d | %-15s | %-15s | %-19s | %-19s |\n",
                req.requestId,
                req.customer.name.length() > 15 ? req.customer.name.substring(0, 12) + "..." : req.customer.name,
                req.driver.name.length() > 15 ? req.driver.name.substring(0, 12) + "..." : req.driver.name,
                req.pickupLocation.length() > 19 ? req.pickupLocation.substring(0, 16) + "..." : req.pickupLocation,
                req.status);
            found = true;
        }
        System.out.println("+-----------+-----------------+-----------------+---------------------+---------------------+");
        if (!found) System.out.println("No trip requests found.");
    }

    // ============== DRIVER METHODS ==============

    static void driverRegisterOrLogin() {
        System.out.println("\n1. Register\n2. Login");
        System.out.print("Enter choice: ");
        int ch = sc.nextInt();
        sc.nextLine();
        if (ch == 1) addDriver();
        else driverLogin();
    }

    static void addDriver() {
        System.out.println("\n--- DRIVER REGISTRATION ---");
        System.out.print("Enter Driver Name: ");
        String name = sc.nextLine();
        System.out.print("Create Username: ");
        String username = sc.nextLine();
        System.out.print("Create Password: ");
        String password = sc.nextLine();
        System.out.print("Enter License Number: ");
        String license = sc.nextLine();
        System.out.print("Enter Phone Number: ");
        String phone = sc.nextLine();

        if (driverLogin.containsKey(username)) {
            System.out.println("Username already exists! Try another.");
            return;
        }

        Driver d = new Driver(nextDriverId, name, username, password, license, phone, true, 0.0);
        drivers.add(d);
        driverLogin.put(username, d);
        driversById.put(d.driverId, d);
        availableDriversQueue.add(d);
        FileManager.appendLine(DRIVER_FILE, d.toTextLine());
        System.out.println("Driver registered successfully! Your Driver ID: " + nextDriverId);
        nextDriverId++;
    }

    static void driverLogin() {
        if (drivers.isEmpty()) {
            System.out.println("No drivers registered! Please register first.");
            return;
        }
        System.out.print("Enter Username: ");
        String username = sc.nextLine();
        System.out.print("Enter Password: ");
        String password = sc.nextLine();
        Driver d = driverLogin.get(username);
        if (d == null || !d.password.equals(password)) {
            System.out.println("Invalid username or password!");
            return;
        }
        System.out.println("Login successful! Welcome " + d.name);
        driverMenu(d);
    }

    static void driverMenu(Driver d) {
        while (true) {
            System.out.println("\n--- DRIVER MENU ---");
            System.out.println("1. View Pending Trip Requests (" + d.pendingRequests.size() + ")");
            System.out.println("2. View My Assigned Trips");
            System.out.println("3. View Trip Details");
            System.out.println("4. Start Trip");
            System.out.println("5. Complete Trip (Enter KM)");
            System.out.println("6. Track My Status");
            System.out.println("7. View Earnings");
            System.out.println("8. Performance Analytics");
            System.out.println("9. Logout");
            System.out.print("Enter choice: ");
            int ch = sc.nextInt();
            sc.nextLine();

            switch (ch) {
                case 1 -> viewPendingRequests(d);
                case 2 -> viewAssignedTrips(d);
                case 3 -> viewTripDetails(d);
                case 4 -> startTrip(d);
                case 5 -> completeTrip(d);
                case 6 -> trackDriverStatus(d);
                case 7 -> viewDriverEarnings(d);
                case 8 -> driverPerformanceAnalytics(d);
                case 9 -> {
                    System.out.println("Logged out successfully!");
                    return;
                }
                default -> System.out.println("Invalid choice!");
            }
        }
    }

    static void viewPendingRequests(Driver d) {
        d.pendingRequests.clear();
        for (TripRequest req : allRequests) {
            if (req.driver.driverId == d.driverId && req.status.equals("PENDING")) {
                d.pendingRequests.add(req);
            }
        }

        System.out.println("\n--- PENDING TRIP REQUESTS ---");
        if (d.pendingRequests.isEmpty()) {
            System.out.println("No pending requests.");
            return;
        }

        System.out.println("+-----------+-----------------+---------------------+---------------------+----------+");
        System.out.println("| RequestID | Customer        | Pickup              | Drop                | Time     |");
        System.out.println("+-----------+-----------------+---------------------+---------------------+----------+");
        for (TripRequest req : d.pendingRequests) {
            System.out.printf("| %-9d | %-15s | %-19s | %-19s | %-8s |\n",
                req.requestId,
                req.customer.name.length() > 15 ? req.customer.name.substring(0, 12) + "..." : req.customer.name,
                req.pickupLocation.length() > 19 ? req.pickupLocation.substring(0, 16) + "..." : req.pickupLocation,
                req.dropLocation.length() > 19 ? req.dropLocation.substring(0, 16) + "..." : req.dropLocation,
                req.pickupTime.format(timeFormatter));
        }
        System.out.println("+-----------+-----------------+---------------------+---------------------+----------+");

        System.out.print("Enter Request ID to respond (0 to skip): ");
        int reqId = sc.nextInt();
        sc.nextLine();
        if (reqId == 0) return;

        for (TripRequest req : d.pendingRequests) {
            if (req.requestId == reqId) {
                System.out.println("1. Accept");
                System.out.println("2. Reject");
                System.out.print("Enter choice: ");
                int choice = sc.nextInt();
                sc.nextLine();

                if (choice == 1) {
                    req.status = "ACCEPTED";
                    req.driverResponseTime = LocalDateTime.now();

                    Rental newRental = new Rental(
                        nextRentalId, req.customer, req.vehicle, d,
                        req.pickupLocation, req.dropLocation, "WITH_DRIVER"
                    );
                    newRental.rentDate = req.pickupDate;
                    newRental.pickupTime = req.pickupTime;

                    allRentals.add(newRental);

                    req.vehicle.available = false;
                    d.available = false;
                    req.customer.rented = true;

                    availableDriversQueue.remove(d);
                    FileManager.appendLine(RENTAL_FILE, newRental.toTextLine());

                    System.out.println("\nTrip accepted! Rental ID: " + nextRentalId);
                    nextRentalId++;

                } else {
                    req.status = "REJECTED";
                    req.vehicle.available = true;
                    req.driver.available = true;
                    if (!availableDriversQueue.contains(d)) availableDriversQueue.add(d);
                    System.out.println("Trip rejected.");
                }

                updateRequestFile();
                updateDriverFile();
                return;
            }
        }
        System.out.println("Invalid Request ID!");
    }

    static void viewAssignedTrips(Driver d) {
        System.out.println("\n--- MY ASSIGNED TRIPS ---");
        System.out.println("+-----------+-----------------+---------------------+---------------------+---------------------+");
        System.out.println("| Rental ID | Customer        | Pickup Location     | Drop Location       | Status              |");
        System.out.println("+-----------+-----------------+---------------------+---------------------+---------------------+");
        boolean found = false;
        for (Rental r : allRentals) {
            if (r.driver != null && r.driver.driverId == d.driverId &&
                (r.status.equals("ACCEPTED") || r.status.equals("ONGOING"))) {
                System.out.printf("| %-9d | %-15s | %-19s | %-19s | %-19s |\n",
                    r.rentalId,
                    r.customer.name.length() > 15 ? r.customer.name.substring(0, 12) + "..." : r.customer.name,
                    r.pickupLocation.length() > 19 ? r.pickupLocation.substring(0, 16) + "..." : r.pickupLocation,
                    r.dropLocation != null ? (r.dropLocation.length() > 19 ? r.dropLocation.substring(0, 16) + "..." : r.dropLocation) : "Not set",
                    r.status);
                found = true;
            }
        }
        System.out.println("+-----------+-----------------+---------------------+---------------------+---------------------+");
        if (!found) System.out.println("No assigned trips.");
    }

    static void viewTripDetails(Driver d) {
        System.out.print("Enter Rental ID: ");
        int rid = sc.nextInt();
        sc.nextLine();
        for (Rental r : allRentals) {
            if (r.rentalId == rid && r.driver != null && r.driver.driverId == d.driverId) {
                System.out.println("\n--- TRIP DETAILS ---");
                System.out.println("+---------------------+----------------------------------------+");
                System.out.printf("| %-19s | %-38s |\n", "Rental ID", r.rentalId);
                System.out.printf("| %-19s | %-38s |\n", "Customer", r.customer.name);
                System.out.printf("| %-19s | %-38s |\n", "Vehicle", r.vehicle.brand + " " + r.vehicle.model);
                System.out.printf("| %-19s | %-38s |\n", "Pickup Location", r.pickupLocation);
                System.out.printf("| %-19s | %-38s |\n", "Drop Location", r.dropLocation != null ? r.dropLocation : "Not set");
                System.out.printf("| %-19s | %-38s |\n", "Pickup Time", r.pickupTime != null ? r.pickupTime.format(timeFormatter) : "Not set");
                System.out.printf("| %-19s | %-38s |\n", "Start Time", r.startTime != null ? r.startTime.format(DateTimeFormatter.ofPattern("dd/MM HH:mm")) : "Not started");
                System.out.printf("| %-19s | %-38s |\n", "Status", r.status);
                System.out.println("+---------------------+----------------------------------------+");
                return;
            }
        }
        System.out.println("Trip not found!");
    }

    static void startTrip(Driver d) {
        System.out.print("Enter Rental ID: ");
        int rid = sc.nextInt();
        sc.nextLine();
        for (Rental r : allRentals) {
            if (r.rentalId == rid && r.driver != null && r.driver.driverId == d.driverId) {
                if (!r.status.equals("ACCEPTED")) {
                    System.out.println("Trip cannot be started. Current status: " + r.status);
                    return;
                }
                r.startTrip();
                System.out.println("Trip started at " + r.startTime.format(DateTimeFormatter.ofPattern("dd/MM HH:mm")));
                updateRentalFile();
                return;
            }
        }
        System.out.println("Rental not found!");
    }

    static void completeTrip(Driver d) {
        System.out.print("Enter Rental ID: ");
        int rid = sc.nextInt();
        sc.nextLine();
        for (Rental r : allRentals) {
            if (r.rentalId == rid && r.driver != null && r.driver.driverId == d.driverId) {
                if (!r.status.equals("ONGOING")) {
                    System.out.println("Trip cannot be completed. Current status: " + r.status);
                    return;
                }
                System.out.print("Enter total distance traveled (km): ");
                double distance = sc.nextDouble();
                sc.nextLine();
                System.out.print("Enter drop location: ");
                String dropLocation = sc.nextLine();
                System.out.print("Any damage? (yes/no): ");
                boolean damage = sc.nextLine().equalsIgnoreCase("yes");

                int hours = (int) ChronoUnit.HOURS.between(r.startTime, LocalDateTime.now());
                if (hours == 0) hours = 1;

                double amount = r.vehicle.calculateRentWithDriver(hours, distance);
                if (damage) amount += 2000;

                System.out.println("\n=== TRIP SUMMARY ===");
                System.out.println("Total Hours: " + hours);
                System.out.println("Total KM: " + distance);
                System.out.println("Damage: " + (damage ? "Yes (+Rs.2000)" : "No"));
                System.out.println("Total Amount: Rs." + amount);
                System.out.println("====================");

                r.completeTrip(distance, dropLocation, damage, null);
                updateRentalFile();
                System.out.println("Trip completed! Customer can now pay.");
                return;
            }
        }
        System.out.println("Rental not found!");
    }

    static void trackDriverStatus(Driver d) {
        System.out.println("\n--- DRIVER STATUS ---");
        System.out.println("+---------------------+----------------------------------------+");
        System.out.printf("| %-19s | %-38s |\n", "Driver ID", d.driverId);
        System.out.printf("| %-19s | %-38s |\n", "Name", d.name);
        System.out.printf("| %-19s | %-38s |\n", "Username", d.username);
        System.out.printf("| %-19s | %-38s |\n", "Available", d.available ? "Yes" : "No");
        System.out.printf("| %-19s | %-38.2f |\n", "Rating", d.rating);
        System.out.printf("| %-19s | %-38s |\n", "License", d.licenseNumber);
        System.out.printf("| %-19s | %-38s |\n", "Phone", d.phone);
        System.out.printf("| %-19s | %-38d |\n", "Pending Requests", d.pendingRequests.size());
        System.out.println("+---------------------+----------------------------------------+");
    }

    static void viewDriverEarnings(Driver d) {
        double earnings = 0;
        int trips = 0;
        double totalHours = 0;
        double totalKm = 0;
        for (Rental r : allRentals) {
            if (r.driver != null && r.driver.driverId == d.driverId && r.status.equals("COMPLETED")) {
                int hours = r.hours > 0 ? r.hours : 1;
                double tripEarning = (hours * 50.0) + (r.distance * 8.0);
                earnings += tripEarning;
                totalHours += hours;
                totalKm += r.distance;
                trips++;
            }
        }
        System.out.println("\n--- DRIVER EARNINGS ---");
        System.out.println("+---------------------+----------------------------------------+");
        System.out.printf("| %-19s | %-38d |\n", "Total Completed Trips", trips);
        System.out.printf("| %-19s | %-38.1f |\n", "Total Hours Driven", totalHours);
        System.out.printf("| %-19s | %-38.1f |\n", "Total KM Covered", totalKm);
        System.out.printf("| %-19s | Rs.%-36.2f |\n", "Total Earnings", earnings);
        System.out.printf("| %-19s | Rs.%-36.2f |\n", "Average per Trip", (trips > 0 ? earnings / trips : 0));
        System.out.printf("| %-19s | %-38.2f |\n", "Current Rating", d.rating);
        System.out.println("+---------------------+----------------------------------------+");
        System.out.println("  (Pay rate: Rs.50/hour + Rs.8/km)");
    }

    static void updateRequestFile() {
        List<String> lines = new ArrayList<>();
        for (TripRequest req : allRequests) lines.add(req.toTextLine());
        FileManager.overwriteFile(REQUEST_FILE, lines);
    }

    static void updateDriverFile() {
        List<String> lines = new ArrayList<>();
        for (Driver d : drivers) lines.add(d.toTextLine());
        FileManager.overwriteFile(DRIVER_FILE, lines);
    }

    static void updateRentalFile() {
        List<String> lines = new ArrayList<>();
        for (Rental r : allRentals) lines.add(r.toTextLine());
        FileManager.overwriteFile(RENTAL_FILE, lines);
    }

    // ============== CUSTOMER METHODS ==============

    static void customerRegisterOrLogin() {
        System.out.println("\n1. Register\n2. Login");
        System.out.print("Enter choice: ");
        int ch = sc.nextInt();
        sc.nextLine();
        if (ch == 1) addCustomer();
        else customerLogin();
    }

    static void addCustomer() {
        System.out.println("\n--- CUSTOMER REGISTRATION ---");
        System.out.print("Enter Customer Name: ");
        String name = sc.nextLine();
        System.out.print("Create Username: ");
        String username = sc.nextLine();
        System.out.print("Create Password: ");
        String password = sc.nextLine();
        System.out.print("Enter Phone Number: ");
        String phone = sc.nextLine();
        System.out.print("Enter Address: ");
        String address = sc.nextLine();

        if (customerLogin.containsKey(username)) {
            System.out.println("Username already exists! Try another.");
            return;
        }

        Customer c = new Customer(nextCustomerId, name, username, password, phone, address, false, 0);
        customers.add(c);
        customerLogin.put(username, c);
        customersById.put(c.customerId, c);
        FileManager.appendLine(CUSTOMER_FILE, c.toTextLine());
        System.out.println("Customer registered successfully! Your Customer ID: " + nextCustomerId);
        nextCustomerId++;
    }

    static void customerLogin() {
        if (customers.isEmpty()) {
            System.out.println("No customers registered! Please register first.");
            return;
        }
        System.out.print("Enter Username: ");
        String username = sc.nextLine();
        System.out.print("Enter Password: ");
        String password = sc.nextLine();
        Customer c = customerLogin.get(username);
        if (c == null || !c.password.equals(password)) {
            System.out.println("Invalid username or password!");
            return;
        }
        System.out.println("Login successful! Welcome " + c.name);
        customerMenu(c);
    }

    static void customerMenu(Customer c) {
        while (true) {
            System.out.println("\n--- CUSTOMER MENU ---");
            System.out.println("1. Rent Vehicle (Self Drive)");
            System.out.println("2. Rent Vehicle (With Driver)");
            System.out.println("3. Return Vehicle (Self Drive Only)");
            System.out.println("4. View My Rentals");
            System.out.println("5. Cancel Trip");
            System.out.println("6. Check Request Status");
            System.out.println("7. Pay & Complete (With Driver Only)");
            System.out.println("8. Trip History & Analytics");
            System.out.println("9. Logout");
            System.out.print("Enter choice: ");
            int ch = sc.nextInt();
            sc.nextLine();

            switch (ch) {
                case 1 -> rentVehicleSelfDrive(c);
                case 2 -> rentVehicleWithDriver(c);
                case 3 -> returnVehicleSelfDrive(c);
                case 4 -> viewCustomerRentals(c);
                case 5 -> cancelTrip(c);
                case 6 -> checkRequestStatus(c);
                case 7 -> payAndCompleteTrip(c);
                case 8 -> customerTripHistory(c);
                case 9 -> {
                    System.out.println("Logged out successfully!");
                    return;
                }
                default -> System.out.println("Invalid choice!");
            }
        }
    }

    static void rentVehicleSelfDrive(Customer c) {
        showAvailableVehicles();
        System.out.print("Enter Vehicle ID: ");
        int vid = sc.nextInt();
        sc.nextLine();
        Vehicle v = vehiclesById.get(vid);
        if (v == null || !v.available) {
            System.out.println("Vehicle not available!");
            return;
        }
        System.out.print("Number of days: ");
        int days = sc.nextInt();
        sc.nextLine();
        double rentAmount = v.calculateRentSelfDrive(days);

        System.out.println("\n=== PRICING ===");
        System.out.println("Rent per day: Rs." + v.rentPerDay);
        System.out.println("Total: Rs." + rentAmount);
        System.out.println("==============");

        System.out.print("Do you want to use loyalty points? (yes/no): ");
        String lp = sc.nextLine();
        int pointsUsed = 0;
        if (lp.equalsIgnoreCase("yes") && c.loyaltyPoints > 0) {
            pointsUsed = Math.min(c.loyaltyPoints, (int)(rentAmount / 10));
            rentAmount -= pointsUsed * 10;
            c.loyaltyPoints -= pointsUsed;
            System.out.println("Used " + pointsUsed + " loyalty points. Saved Rs." + (pointsUsed * 10));
        }

        System.out.print("Payment mode (Cash/Card/UPI/Wallet): ");
        String paymentMode = sc.nextLine();

        double gst = rentAmount * 0.05;
        double finalAmount = rentAmount + gst;

        Rental rental = new Rental(nextRentalId, c, v, null, "", "", "SELF_DRIVE");
        rental.days = days;
        rental.rentAmount = finalAmount;
        rental.originalRentAmount = rentAmount;
        rental.paymentMode = paymentMode;
        rental.status = "ACTIVE";
        rental.active = true;
        allRentals.add(rental);

        v.available = false;
        c.rented = true;

        FileManager.appendLine(RENTAL_FILE, rental.toTextLine());
        
        // Generate invoice
        generateInvoice(rental, finalAmount, paymentMode, gst, pointsUsed, rentAmount, pointsUsed * 10);
        
        System.out.println("Vehicle rented successfully! Rental ID: " + nextRentalId);
        System.out.println("Total Paid: Rs." + finalAmount);
        System.out.println("Note: When returning vehicle, you will pay only for late fees or damage.");
        nextRentalId++;
    }

    static void rentVehicleWithDriver(Customer c) {
        showAvailableVehicles();
        System.out.print("Enter Vehicle ID: ");
        int vid = sc.nextInt();
        sc.nextLine();
        Vehicle v = vehiclesById.get(vid);
        if (v == null || !v.available) {
            System.out.println("Vehicle not available!");
            return;
        }

        System.out.print("Pickup Location: ");
        String pickup = sc.nextLine();
        System.out.print("Drop Location: ");
        String drop = sc.nextLine();
        System.out.print("Pickup Date (yyyy-mm-dd): ");
        LocalDate pickupDate = LocalDate.parse(sc.nextLine());
        System.out.print("Pickup Time (HH:MM): ");
        LocalTime pickupTime = LocalTime.parse(sc.nextLine());

        // Show available drivers for this date and time
        showAvailableDriversForDateTime(pickupDate, pickupTime);
        ArrayList<Driver> availableDrivers = getAvailableDriversAtTime(pickupDate, pickupTime);
        
        if (availableDrivers.isEmpty()) {
            System.out.println("No drivers available at this time. Please choose a different time.");
            return;
        }
        
        System.out.println("\nDo you want to:");
        System.out.println("1. Choose a specific driver");
        System.out.println("2. Randomly assign any available driver");
        System.out.print("Enter choice: ");
        int driverChoice = sc.nextInt();
        sc.nextLine();
        
        Driver d = null;
        
        if (driverChoice == 1) {
            System.out.print("Enter Driver ID: ");
            int did = sc.nextInt();
            sc.nextLine();
            d = driversById.get(did);
            if (d == null || !d.available || !isDriverAvailableAtTime(d, pickupDate, pickupTime)) {
                System.out.println("Driver not available at this time!");
                return;
            }
        } else if (driverChoice == 2) {
            Random rand = new Random();
            d = availableDrivers.get(rand.nextInt(availableDrivers.size()));
            System.out.println("Randomly assigned driver: " + d.name + " (ID: " + d.driverId + ")");
        } else {
            System.out.println("Invalid choice!");
            return;
        }

        System.out.println("\n=== PRICING INFO ===");
        System.out.println("Rs.100 per hour + Rs.15 per km");
        System.out.println("====================");

        System.out.print("Do you want to use loyalty points? (yes/no): ");
        String lp = sc.nextLine();

        TripRequest request = new TripRequest(
            nextRequestId, c, v, pickup, drop, pickupDate, pickupTime, d
        );
        allRequests.add(request);
        d.pendingRequests.add(request);

        v.available = false;
        d.available = false;
        availableDriversQueue.remove(d);
        c.rented = true;

        FileManager.appendLine(REQUEST_FILE, request.toTextLine());
        updateDriverFile();

        System.out.println("\n--- REQUEST SENT ---");
        System.out.println("Request ID: " + nextRequestId);
        System.out.println("Driver: " + d.name + " has been notified.");
        System.out.println("Driver must respond within 15 minutes.");
        if (lp.equalsIgnoreCase("yes") && c.loyaltyPoints > 0) {
            System.out.println("Loyalty points will be applied during payment.");
        }
        nextRequestId++;
    }

    static void returnVehicleSelfDrive(Customer c) {
        System.out.println("\n--- RETURN SELF DRIVE VEHICLE ---");
        ArrayList<Rental> activeSelfDrive = new ArrayList<>();
        for (Rental r : allRentals) {
            if (r.customer.customerId == c.customerId &&
                r.rentalType.equals("SELF_DRIVE") &&
                r.status.equals("ACTIVE")) {
                activeSelfDrive.add(r);
            }
        }
        if (activeSelfDrive.isEmpty()) {
            System.out.println("No active self-drive rentals found.");
            return;
        }

        System.out.println("+-----------+-----------------+---------------------+------------+");
        System.out.println("| Rental ID | Vehicle         | Rent Date           | Days       |");
        System.out.println("+-----------+-----------------+---------------------+------------+");
        for (Rental r : activeSelfDrive) {
            String vehicleInfo = r.vehicle.brand + " " + r.vehicle.model;
            System.out.printf("| %-9d | %-15s | %-19s | %-10d |\n",
                r.rentalId,
                vehicleInfo.length() > 15 ? vehicleInfo.substring(0, 12) + "..." : vehicleInfo,
                r.rentDate, r.days);
        }
        System.out.println("+-----------+-----------------+---------------------+------------+");

        System.out.print("Enter Rental ID to return: ");
        int rid = sc.nextInt();
        sc.nextLine();

        for (Rental r : activeSelfDrive) {
            if (r.rentalId == rid) {
                System.out.print("Actual return date (yyyy-mm-dd): ");
                LocalDate actualReturn = LocalDate.parse(sc.nextLine());
                long daysUsed = ChronoUnit.DAYS.between(r.rentDate, actualReturn);
                if (daysUsed == 0) daysUsed = 1;

                double extraPayment = 0;
                if (daysUsed > r.days) {
                    int extraDays = (int)(daysUsed - r.days);
                    double lateFee = extraDays * r.vehicle.rentPerDay * 1.5;
                    extraPayment += lateFee;
                    System.out.println("Late return fee: Rs." + lateFee + " (" + extraDays + " days extra @ 1.5x)");
                }

                System.out.print("Any damage? (yes/no): ");
                String dmg = sc.nextLine();
                if (dmg.equalsIgnoreCase("yes")) {
                    extraPayment += 2000;
                    r.damage = true;
                    System.out.println("Damage fee applied: Rs.2000");
                }

                if (extraPayment > 0) {
                    System.out.print("Payment mode for extra charges (Cash/Card/UPI/Wallet): ");
                    String pm = sc.nextLine();
                    System.out.println("Extra Payment of Rs." + extraPayment + " successful via " + pm);
                    r.rentAmount += extraPayment;
                    r.originalRentAmount += extraPayment;
                    r.paymentMode = pm + " + " + r.paymentMode;
                } else {
                    System.out.println("No extra charges. Vehicle returned successfully!");
                }

                r.status = "COMPLETED";
                r.returnDate = actualReturn;
                r.vehicle.available = true;
                c.rented = false;

                updateRentalFile();
                updateDriverFile();
                System.out.println("Vehicle returned successfully!");
                return;
            }
        }
        System.out.println("Invalid Rental ID!");
    }

    static void viewCustomerRentals(Customer c) {
        System.out.println("\n--- MY RENTALS ---");
        System.out.println("+-----------+-----------------+---------------------+------------+---------------------+----------+");
        System.out.println("| Rental ID | Vehicle         | Date                | Amount     | Type                | Status   |");
        System.out.println("+-----------+-----------------+---------------------+------------+---------------------+----------+");
        boolean found = false;
        for (Rental r : allRentals) {
            if (r.customer.customerId == c.customerId) {
                String vehicleInfo = r.vehicle.brand + " " + r.vehicle.model;
                String type = r.rentalType.equals("SELF_DRIVE") ? "Self Drive" : "With Driver";
                System.out.printf("| %-9d | %-15s | %-19s | Rs.%-7.0f | %-19s | %-10s |\n",
                    r.rentalId,
                    vehicleInfo.length() > 15 ? vehicleInfo.substring(0, 12) + "..." : vehicleInfo,
                    r.rentDate, r.rentAmount, type, r.status);
                found = true;
            }
        }
        System.out.println("+-----------+-----------------+---------------------+------------+---------------------+----------+");
        if (!found) System.out.println("No rentals found.");
    }

    static void checkRequestStatus(Customer c) {
        System.out.println("\n--- MY TRIP REQUESTS ---");
        System.out.println("+-----------+-----------------+---------------------+---------------------+---------------------+");
        System.out.println("| RequestID | Driver          | Pickup              | Drop                | Status              |");
        System.out.println("+-----------+-----------------+---------------------+---------------------+---------------------+");
        boolean found = false;
        for (TripRequest req : allRequests) {
            if (req.customer.customerId == c.customerId) {
                System.out.printf("| %-9d | %-15s | %-19s | %-19s | %-19s |\n",
                    req.requestId,
                    req.driver.name.length() > 15 ? req.driver.name.substring(0, 12) + "..." : req.driver.name,
                    req.pickupLocation.length() > 19 ? req.pickupLocation.substring(0, 16) + "..." : req.pickupLocation,
                    req.dropLocation.length() > 19 ? req.dropLocation.substring(0, 16) + "..." : req.dropLocation,
                    req.status);
                found = true;
            }
        }
        System.out.println("+-----------+-----------------+---------------------+---------------------+---------------------+");
        if (!found) System.out.println("No requests found.");
    }

    static void cancelTrip(Customer c) {
        System.out.print("Enter Rental/Request ID to cancel: ");
        int rid = sc.nextInt();
        sc.nextLine();

        // Check active WITH_DRIVER rentals (ACCEPTED or ONGOING)
        for (Rental r : allRentals) {
            if (r.rentalId == rid && r.customer.customerId == c.customerId &&
                r.rentalType.equals("WITH_DRIVER") &&
                (r.status.equals("ACCEPTED") || r.status.equals("ONGOING"))) {

                double cancellationFee = r.calculateCancellationFee();
                long minutesSince = ChronoUnit.MINUTES.between(r.bookingTime, LocalDateTime.now());

                System.out.println("\n--- CANCELLATION POLICY ---");
                if (r.status.equals("ONGOING")) {
                    System.out.println("Trip is already in progress.");
                    System.out.println("Cancellation Fee: Rs." + (int)cancellationFee + " (trip started)");
                } else if (minutesSince <= 2) {
                    System.out.println("Cancelled within 2 minutes of booking.");
                    System.out.println("Cancellation Fee: FREE");
                } else if (minutesSince <= 5) {
                    System.out.println("Cancelled " + minutesSince + " minutes after booking.");
                    System.out.println("Cancellation Fee: Rs." + (int)cancellationFee + " (small fee applies)");
                } else {
                    System.out.println("Cancelled " + minutesSince + " minutes after booking. Driver was waiting.");
                    System.out.println("Cancellation Fee: Rs." + (int)cancellationFee);
                }
                System.out.println("---------------------------");

                if (cancellationFee > 0) {
                    System.out.print("Confirm cancellation and pay Rs." + (int)cancellationFee + "? (yes/no): ");
                    String confirm = sc.nextLine();
                    if (!confirm.equalsIgnoreCase("yes")) {
                        System.out.println("Cancellation aborted.");
                        return;
                    }
                    System.out.print("Payment mode (Cash/Card/UPI/Wallet): ");
                    String pm = sc.nextLine();
                    System.out.println("Cancellation fee of Rs." + (int)cancellationFee + " paid via " + pm + ".");
                    r.rentAmount = cancellationFee;
                    r.originalRentAmount = cancellationFee;
                    r.paymentMode = pm;
                } else {
                    System.out.print("Confirm free cancellation? (yes/no): ");
                    String confirm = sc.nextLine();
                    if (!confirm.equalsIgnoreCase("yes")) {
                        System.out.println("Cancellation aborted.");
                        return;
                    }
                }

                r.status = "CANCELLED";
                r.active = false;
                r.vehicle.available = true;
                c.rented = false;

                if (r.driver != null) {
                    r.driver.available = true;
                    if (!availableDriversQueue.contains(r.driver)) availableDriversQueue.add(r.driver);
                }

                updateRentalFile();
                updateDriverFile();
                System.out.println("Trip cancelled successfully!");
                return;
            }
        }

        // Check PENDING trip requests
        for (TripRequest req : allRequests) {
            if (req.requestId == rid && req.customer.customerId == c.customerId && req.status.equals("PENDING")) {
                long minutesSince = ChronoUnit.MINUTES.between(req.requestTime, LocalDateTime.now());
                double cancellationFee = 0;

                System.out.println("\n--- CANCELLATION POLICY ---");
                if (minutesSince <= 2) {
                    System.out.println("Cancelled within 2 minutes. Cancellation Fee: FREE");
                    cancellationFee = 0;
                } else if (minutesSince <= 5) {
                    cancellationFee = 50;
                    System.out.println("Cancelled after " + minutesSince + " minutes. Cancellation Fee: Rs.50");
                } else {
                    cancellationFee = 150;
                    System.out.println("Cancelled after " + minutesSince + " minutes. Cancellation Fee: Rs.150");
                }
                System.out.println("---------------------------");

                if (cancellationFee > 0) {
                    System.out.print("Confirm cancellation and pay Rs." + (int)cancellationFee + "? (yes/no): ");
                    String confirm = sc.nextLine();
                    if (!confirm.equalsIgnoreCase("yes")) {
                        System.out.println("Cancellation aborted.");
                        return;
                    }
                    System.out.print("Payment mode (Cash/Card/UPI/Wallet): ");
                    String pm = sc.nextLine();
                    System.out.println("Cancellation fee of Rs." + (int)cancellationFee + " paid via " + pm + ".");
                } else {
                    System.out.print("Confirm free cancellation? (yes/no): ");
                    String confirm = sc.nextLine();
                    if (!confirm.equalsIgnoreCase("yes")) {
                        System.out.println("Cancellation aborted.");
                        return;
                    }
                }

                req.status = "CANCELLED";
                req.vehicle.available = true;
                req.driver.available = true;
                c.rented = false;

                if (!availableDriversQueue.contains(req.driver)) availableDriversQueue.add(req.driver);

                updateRequestFile();
                updateDriverFile();
                System.out.println("Request cancelled successfully!");
                return;
            }
        }

        System.out.println("Active rental/request not found or cannot be cancelled!");
    }

    static void payAndCompleteTrip(Customer c) {
        System.out.println("\n--- TRIPS READY FOR PAYMENT ---");
        ArrayList<Rental> pendingPayments = new ArrayList<>();
        for (Rental r : allRentals) {
            if (r.customer.customerId == c.customerId &&
                r.rentalType.equals("WITH_DRIVER") &&
                r.status.equals("COMPLETED") && r.paymentMode == null) {
                pendingPayments.add(r);
            }
        }

        if (pendingPayments.isEmpty()) {
            System.out.println("No trips ready for payment.");
            return;
        }

        System.out.println("+-----------+-----------------+---------------------+------------+---------------------+");
        System.out.println("| Rental ID | Vehicle         | Date                | Amount     | Type                |");
        System.out.println("+-----------+-----------------+---------------------+------------+---------------------+");
        for (Rental r : pendingPayments) {
            String vehicleInfo = r.vehicle.brand + " " + r.vehicle.model;
            double displayAmount = r.originalRentAmount > 0 ? r.originalRentAmount : r.rentAmount;
            System.out.printf("| %-9d | %-15s | %-19s | Rs.%-7.0f | %-19s |\n",
                r.rentalId,
                vehicleInfo.length() > 15 ? vehicleInfo.substring(0, 12) + "..." : vehicleInfo,
                r.rentDate, displayAmount, "With Driver");
        }
        System.out.println("+-----------+-----------------+---------------------+------------+---------------------+");

        System.out.print("Enter Rental ID to pay: ");
        int rid = sc.nextInt();
        sc.nextLine();

        for (Rental r : pendingPayments) {
            if (r.rentalId == rid) {
                double amountToPay = r.originalRentAmount > 0 ? r.originalRentAmount : r.rentAmount;
                double subtotal = amountToPay;
                double discount = 0;
                int pointsUsed = 0;

                System.out.println("Total Amount: Rs." + amountToPay);
                System.out.println("\nPayment Options:");
                System.out.println("1. Cash");
                System.out.println("2. Card");
                System.out.println("3. UPI");
                System.out.println("4. Wallet");
                System.out.println("5. Use Loyalty Points (10 points = Rs.10)");
                System.out.print("Choose payment mode: ");
                int payChoice = sc.nextInt();
                sc.nextLine();

                String paymentMode = "";
                double finalAmount = amountToPay;

                switch (payChoice) {
                    case 1: paymentMode = "Cash"; break;
                    case 2: paymentMode = "Card"; break;
                    case 3: paymentMode = "UPI"; break;
                    case 4: paymentMode = "Wallet"; break;
                    case 5:
                        int pointsNeeded = (int) Math.ceil(amountToPay / 10);
                        if (c.loyaltyPoints >= pointsNeeded) {
                            pointsUsed = pointsNeeded;
                            discount = pointsNeeded * 10;
                            finalAmount = amountToPay - discount;
                            c.loyaltyPoints -= pointsNeeded;
                            paymentMode = "Loyalty Points";
                            System.out.println("Payment successful using " + pointsNeeded + " loyalty points!");
                        } else {
                            System.out.println("Insufficient loyalty points! Need " + pointsNeeded + ", you have " + c.loyaltyPoints);
                            System.out.print("Choose payment mode (1-4): ");
                            int newChoice = sc.nextInt();
                            sc.nextLine();
                            switch (newChoice) {
                                case 1: paymentMode = "Cash"; break;
                                case 2: paymentMode = "Card"; break;
                                case 3: paymentMode = "UPI"; break;
                                case 4: paymentMode = "Wallet"; break;
                            }
                        }
                        break;
                }

                if (!paymentMode.equals("Loyalty Points") && finalAmount > 0) {
                    System.out.println("Payment of Rs." + finalAmount + " successful via " + paymentMode);
                }

                double gst = finalAmount * 0.05;
                double finalWithGst = finalAmount + gst;
                
                r.paymentMode = paymentMode;
                r.rentAmount = finalWithGst;
                r.vehicle.available = true;
                
                // Generate invoice
                generateInvoice(r, finalWithGst, paymentMode, gst, pointsUsed, subtotal, discount);

                if (r.driver != null) {
                    r.driver.available = true;
                    if (!availableDriversQueue.contains(r.driver)) availableDriversQueue.add(r.driver);

                    System.out.print("Rate your driver (1-5 stars): ");
                    int rating = sc.nextInt();
                    sc.nextLine();
                    if (rating >= 1 && rating <= 5) {
                        r.driver.addRating(rating);
                        r.customerRating = rating;
                        System.out.println("Thank you for rating the driver!");
                    }
                }

                c.rented = false;
                c.loyaltyPoints += 10;

                updateRentalFile();
                updateDriverFile();
                System.out.println("Payment completed! Thank you for using our service.");
                return;
            }
        }
        System.out.println("Invalid Rental ID!");
    }

    static void revenueDashboard() {
        System.out.print("Enter Start Date (yyyy-mm-dd): ");
        LocalDate start = LocalDate.parse(sc.nextLine());
        System.out.print("Enter End Date (yyyy-mm-dd): ");
        LocalDate end = LocalDate.parse(sc.nextLine());

        double revenue = 0;
        int trips = 0, active = 0;
        String topDriver = "N/A";
        double topRating = 0;
        String mostCategory = "N/A";
        int suvCount = 0, sedanCount = 0, miniCount = 0, luxuryCount = 0;
        int carCount = 0, bikeCount = 0;

        for (Rental r : allRentals) {
            if (r.status.equals("COMPLETED") && r.paymentMode != null &&
                !r.rentDate.isBefore(start) && !r.rentDate.isAfter(end)) {
                revenue += r.rentAmount;
                trips++;
                if (r.vehicle.type.equalsIgnoreCase("Car")) {
                    carCount++;
                    switch (r.vehicle.category.toLowerCase()) {
                        case "suv": suvCount++; break;
                        case "sedan": sedanCount++; break;
                        case "mini": miniCount++; break;
                        case "luxury": luxuryCount++; break;
                    }
                } else if (r.vehicle.type.equalsIgnoreCase("Bike")) {
                    bikeCount++;
                }
            }
        }

        for (Rental r : allRentals) {
            if (r.status.equals("ACCEPTED") || r.status.equals("ONGOING") || r.status.equals("ACTIVE")) active++;
        }

        for (Driver d : drivers) {
            if (d.rating > topRating) {
                topRating = d.rating;
                topDriver = d.name;
            }
        }

        int maxCat = Math.max(Math.max(suvCount, sedanCount), Math.max(miniCount, luxuryCount));
        if (maxCat == suvCount) mostCategory = "SUV";
        else if (maxCat == sedanCount) mostCategory = "Sedan";
        else if (maxCat == miniCount) mostCategory = "Mini";
        else if (maxCat == luxuryCount) mostCategory = "Luxury";

        System.out.println("\n===================== SYSTEM REPORT =====================");
        System.out.println("+-----------------------------------+------------------+");
        System.out.printf("| %-33s | Rs.%-12.0f |\n", "Total Revenue Earned", revenue);
        System.out.printf("| %-33s | %-16d |\n", "Total Trips Completed", trips);
        System.out.printf("| %-33s | %-16d |\n", "Active Rentals", active);
        System.out.printf("| %-33s | %-16s |\n", "Top Rated Driver", topDriver + " (" + String.format("%.2f", topRating) + ")");
        System.out.printf("| %-33s | %-16s |\n", "Most Rented Car Category", mostCategory);
        System.out.printf("| %-33s | %-16d |\n", "Cars Rented", carCount);
        System.out.printf("| %-33s | %-16d |\n", "Bikes Rented", bikeCount);
        System.out.println("+-----------------------------------+------------------+");
    }

    static Customer findCustomer(int id) { return customersById.get(id); }
    static Vehicle findVehicle(int id) { return vehiclesById.get(id); }
    static Driver findDriver(int id) { return driversById.get(id); }
}