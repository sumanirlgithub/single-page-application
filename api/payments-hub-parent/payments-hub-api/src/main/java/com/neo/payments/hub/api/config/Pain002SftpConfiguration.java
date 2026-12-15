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

    //@Bean
    public ConcurrentMetadataStore sftpMetadataStore() {
        return new SimpleMetadataStore();
    }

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