package de.joeakeem.m28BYJ48;

import com.pi4j.context.Context;
import com.pi4j.io.spi.Spi;
import com.pi4j.io.spi.SpiBus;
import com.pi4j.io.spi.SpiChipSelect;
import com.pi4j.io.spi.SpiConfig;
import com.pi4j.io.spi.SpiMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Max6675 {
    private static final Logger logger = LoggerFactory.getLogger(Max6675.class);
    private static final int OPEN_THERMOCOUPLE_BIT = 0x04;
    private static final int TEMPERATURE_MASK = 0x0FFF;
    private static final double DEGREES_PER_LSB = 0.25;

    private final Spi spi;

    public Max6675(Context pi4j) {
        Spi created = null;
        try {
            SpiConfig config = Spi.newConfigBuilder(pi4j)
                    .id("max6675")
                    .name("MAX6675 Thermocouple")
                    .bus(SpiBus.BUS_0)
                    .chipSelect(SpiChipSelect.CS_0)
                    .baud(1_000_000)
                    .mode(SpiMode.MODE_0)
                    .build();
            created = pi4j.create(config);
        } catch (Exception e) {
            logger.error("Unable to initialize MAX6675 thermocouple", e);
        }
        spi = created;
    }

    public double readTemperatureC() {
        if (spi == null) {
            return Double.NaN;
        }

        byte[] write = new byte[2];
        byte[] read = new byte[2];
        int result = spi.transfer(write, read, read.length);
        if (result < 0) {
            logger.error("MAX6675 SPI transfer failed with code {}", result);
            return Double.NaN;
        }

        int raw = ((read[0] & 0xFF) << 8) | (read[1] & 0xFF);
        if ((raw & OPEN_THERMOCOUPLE_BIT) != 0) {
            logger.warn("MAX6675 reports an open thermocouple");
            return Double.NaN;
        }
        return ((raw >> 3) & TEMPERATURE_MASK) * DEGREES_PER_LSB;
    }

    int getTemp() {
        double temperatureC = readTemperatureC();
        if (Double.isNaN(temperatureC)) {
            return -273;
        }
        return (int) Math.round(temperatureC);
    }

    public void logTemperature() {
        double temperatureC = readTemperatureC();
        if (!Double.isNaN(temperatureC)) {
            logger.info("MAX6675 temperature: {} C", temperatureC);
        }
    }
}
