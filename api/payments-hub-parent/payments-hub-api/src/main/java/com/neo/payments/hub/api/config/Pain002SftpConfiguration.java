
package com.neo.payments.hub.api.config;

import com.neo.payments.hub.business.payment.status.pain002.Pain002FileProcessor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.integration.dsl.IntegrationFlow;
import org.springframework.integration.dsl.Pollers;
import org.springframework.integration.file.filters.AcceptOnceFileListFilter;
import org.springframework.integration.metadata.ConcurrentMetadataStore;
import org.springframework.integration.metadata.SimpleMetadataStore;
import org.springframework.integration.sftp.filters.SftpPersistentAcceptOnceFileListFilter;
import org.springframework.integration.sftp.inbound.SftpInboundFileSynchronizer;
import org.springframework.integration.sftp.inbound.SftpInboundFileSynchronizingMessageSource;
import org.springframework.integration.sftp.session.DefaultSftpSessionFactory;

import java.io.File;
import java.time.Duration;

/**
 * Configures the SFTP integration used to retrieve PAIN.002 payment status
 * reports from the bank.
 *
 * <p>This configuration establishes the SFTP connection, synchronizes remote
 * files to a local directory, prevents previously downloaded files from being
 * downloaded again, and periodically triggers processing of downloaded files.</p>
 *
 * <p>PAIN.002 files are retrieved from the configured remote directory every
 * 10 minutes and passed to {@link Pain002FileProcessor} for parsing and
 * payment status updates.</p>
 *
 * <p>SFTP connection details and directory locations are configured through
 * application properties.</p>
 */
//@Configuration
public class Pain002SftpConfiguration {

    @Value("${bank.sftp.host:localhost}")
    private String host;

    @Value("${bank.sftp.port:22}")
    private int port;

    @Value("${bank.sftp.username:test}")
    private String username;

    @Value("${bank.sftp.password:test}")
    private String password;

    @Value("${bank.sftp.remote-directory:/bank/remote}")
    private String remoteDirectory;

    @Value("${bank.sftp.local-directory:C:/bank/local}")
    private String localDirectory;

    @Value("${bank.sftp.known-hosts:test}")
    private String knownHosts;

    /**
     * Creates the SFTP session factory used to establish connections
     * to the bank's SFTP server.
     *
     * <p>Configures the connection using the supplied host, port and
     * authentication credentials. Server host key verification is enabled
     * using the configured known-hosts file.</p>
     *
     * @return configured SFTP session factory
     */
    //@Bean
    public DefaultSftpSessionFactory sftpSessionFactory() {

        DefaultSftpSessionFactory factory =
                new DefaultSftpSessionFactory();

        factory.setHost(host);
        factory.setPort(port);
        factory.setUser(username);
        factory.setPassword(password);

        factory.setAllowUnknownKeys(false);
        factory.setKnownHostsResource(
                new FileSystemResource(knownHosts)
        );

        return factory;
    }

    /**
     * Creates the metadata store used to track previously synchronized
     * remote SFTP files.
     *
     * <p>The metadata store is used by the persistent accept-once filter
     * to avoid downloading the same remote file repeatedly.</p>
     *
     * @return metadata store for tracking synchronized files
     */
    //@Bean
    public ConcurrentMetadataStore sftpMetadataStore() {
        return new SimpleMetadataStore();
    }

    /**
     * Configures the synchronizer responsible for downloading PAIN.002
     * files from the bank's remote SFTP directory.
     *
     * <p>Remote files are retained on the SFTP server after downloading.
     * The persistent filter prevents files already synchronized from being
     * downloaded again.</p>
     *
     * @param sftpSessionFactory factory used to establish SFTP sessions
     * @param sftpMetadataStore metadata store used to track synchronized files
     * @return configured SFTP inbound file synchronizer
     */
    //@Bean
    public SftpInboundFileSynchronizer pain002FileSynchronizer(
            DefaultSftpSessionFactory sftpSessionFactory,
            ConcurrentMetadataStore sftpMetadataStore) {

        SftpInboundFileSynchronizer synchronizer =
                new SftpInboundFileSynchronizer(sftpSessionFactory);

        synchronizer.setRemoteDirectory(remoteDirectory);
        synchronizer.setDeleteRemoteFiles(false);

        synchronizer.setFilter(
                new SftpPersistentAcceptOnceFileListFilter(
                        sftpMetadataStore,
                        "pain002"
                )
        );

        return synchronizer;
    }

    /**
     * Creates the message source that synchronizes remote PAIN.002 files
     * into the configured local directory.
     *
     * <p>The local directory is created automatically if it does not exist.
     * The local accept-once filter prevents the same downloaded file from
     * being processed repeatedly during the application's runtime.</p>
     *
     * @param pain002FileSynchronizer synchronizer responsible for downloading
     *                                remote PAIN.002 files
     * @return configured SFTP inbound message source
     */
    //@Bean
    public SftpInboundFileSynchronizingMessageSource pain002MessageSource(
            SftpInboundFileSynchronizer pain002FileSynchronizer) {

        SftpInboundFileSynchronizingMessageSource source =
                new SftpInboundFileSynchronizingMessageSource(
                        pain002FileSynchronizer
                );

        source.setLocalDirectory(new File(localDirectory));
        source.setAutoCreateLocalDirectory(true);
        source.setLocalFilter(new AcceptOnceFileListFilter<>());

        return source;
    }

    /**
     * Defines the integration flow that periodically retrieves and processes
     * PAIN.002 files.
     *
     * <p>The flow polls the SFTP message source every 10 minutes. All available
     * files in each polling cycle are passed to {@link Pain002FileProcessor}
     * for processing.</p>
     *
     * @param pain002MessageSource source of downloaded PAIN.002 files
     * @param pain002FileProcessor processor responsible for parsing files
     *                             and updating payment statuses
     * @return configured Spring Integration flow
     */
    //@Bean
    public IntegrationFlow pain002SftpPollingFlow(
            SftpInboundFileSynchronizingMessageSource pain002MessageSource,
            Pain002FileProcessor pain002FileProcessor) {

        return IntegrationFlow
                .from(pain002MessageSource, endpoint ->
                        endpoint.poller(
                                Pollers.fixedDelay(Duration.ofMinutes(10))
                                        .maxMessagesPerPoll(-1)
                        )
                )
                .handle(File.class, (file, headers) -> {
                    pain002FileProcessor.process(file);
                    return null;
                })
                .get();
    }
}
