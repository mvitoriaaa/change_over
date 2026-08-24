package com.foxconn.smtchangeover.exceptions.strategies;

import org.apache.tomcat.util.http.fileupload.impl.FileSizeLimitExceededException;
import org.apache.tomcat.util.http.fileupload.impl.SizeLimitExceededException;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@Component
public class MaxUploadSizeExceededExceptionStrategy implements ExceptionHandlerStrategy {

    @Override
    public boolean supports(Exception ex) {
        return ex instanceof MaxUploadSizeExceededException;
    }

    @Override
    public String handle(Exception ex) {
        MaxUploadSizeExceededException maxUploadSizeEx = (MaxUploadSizeExceededException) ex;
        Throwable rootCause = maxUploadSizeEx.getRootCause();

        if (rootCause instanceof FileSizeLimitExceededException fileEx) {
            String fileName = fileEx.getFileName();
            double actualSizeInMb = (double) fileEx.getActualSize() / (1024 * 1024);
            double permittedSizeInMb = (double) fileEx.getPermittedSize() / (1024 * 1024);

            return String.format(
                    "Upload failed. File '%s' (size read: %.2f MB) exceeded the per-file limit of %.2f MB.",
                    fileName, actualSizeInMb, permittedSizeInMb);

        } else if (rootCause instanceof SizeLimitExceededException requestEx) {
            double actualSizeInMb = (double) requestEx.getActualSize() / (1024 * 1024);
            double permittedSizeInMb = (double) requestEx.getPermittedSize() / (1024 * 1024);

            return String.format(
                    "Upload failed. The total request size (%.2f MB) exceeded the maximum request limit of %.2f MB.",
                    actualSizeInMb, permittedSizeInMb);
        } else {
            return "Upload failed. The file exceeds the maximum allowed size.";
        }
    }
}