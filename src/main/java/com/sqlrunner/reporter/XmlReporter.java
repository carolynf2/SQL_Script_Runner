package com.sqlrunner.reporter;

import com.sqlrunner.model.BatchResult;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Marshaller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.io.StringWriter;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Generates XML reports of batch execution results.
 */
public class XmlReporter {

    private static final Logger logger = LoggerFactory.getLogger(XmlReporter.class);
    private final JAXBContext jaxbContext;

    public XmlReporter() {
        try {
            this.jaxbContext = JAXBContext.newInstance(BatchResult.class);
        } catch (JAXBException e) {
            logger.error("Failed to create JAXB context", e);
            throw new RuntimeException("Failed to initialize XML reporter", e);
        }
    }

    /**
     * Generates an XML report and writes it to a file.
     *
     * @param batchResult the batch execution result
     * @param outputPath the path where the XML file should be written
     * @throws IOException if there's an error writing the file
     */
    public void generateReport(BatchResult batchResult, String outputPath) throws IOException {
        Path path = Paths.get(outputPath);
        File file = path.toFile();

        // Create parent directories if they don't exist
        File parentDir = file.getParentFile();
        if (parentDir != null && !parentDir.exists()) {
            boolean created = parentDir.mkdirs();
            if (created) {
                logger.debug("Created directory: {}", parentDir.getAbsolutePath());
            }
        }

        logger.info("Generating XML report: {}", path.toAbsolutePath());

        try {
            Marshaller marshaller = jaxbContext.createMarshaller();
            marshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, Boolean.TRUE);
            marshaller.setProperty(Marshaller.JAXB_ENCODING, "UTF-8");

            marshaller.marshal(batchResult, file);

            logger.info("XML report generated successfully: {} ({} bytes)",
                    path.toAbsolutePath(), file.length());

        } catch (JAXBException e) {
            logger.error("Failed to generate XML report", e);
            throw new IOException("Failed to generate XML report", e);
        }
    }

    /**
     * Converts a BatchResult to an XML string.
     *
     * @param batchResult the batch execution result
     * @return XML string representation
     * @throws IOException if there's an error during serialization
     */
    public String toXml(BatchResult batchResult) throws IOException {
        try {
            Marshaller marshaller = jaxbContext.createMarshaller();
            marshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, Boolean.TRUE);
            marshaller.setProperty(Marshaller.JAXB_ENCODING, "UTF-8");

            StringWriter writer = new StringWriter();
            marshaller.marshal(batchResult, writer);

            return writer.toString();

        } catch (JAXBException e) {
            logger.error("Failed to convert to XML", e);
            throw new IOException("Failed to convert to XML", e);
        }
    }
}
