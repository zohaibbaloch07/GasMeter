package com.example.gasmeter;

public class BillCalculator {

    public static class Result {
        public final double usedUnits;
        public final double dailyAverage;
        public final double projectedMonthlyUnits;
        public final double estimatedBill;

        public Result(double usedUnits, double dailyAverage, double projectedMonthlyUnits, double estimatedBill) {
            this.usedUnits = usedUnits;
            this.dailyAverage = dailyAverage;
            this.projectedMonthlyUnits = projectedMonthlyUnits;
            this.estimatedBill = estimatedBill;
        }
    }

    public static Result calculate(double currentReading, double prevReading, int daysPassed, double ratePerUnit) {
        double used = Math.max(0.0, currentReading - prevReading);
        double dailyAvg = daysPassed > 0 ? (used / daysPassed) : 0.0;
        double projectedUnits = dailyAvg * 30.0;
        double bill = projectedUnits * ratePerUnit;
        return new Result(used, dailyAvg, projectedUnits, bill);
    }
}
