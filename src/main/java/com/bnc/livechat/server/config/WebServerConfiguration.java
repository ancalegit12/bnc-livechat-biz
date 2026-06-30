package com.bnc.livechat.server.config;

import org.apache.catalina.connector.Connector;
import org.apache.coyote.http11.Http11NioProtocol;
import org.springframework.boot.web.embedded.tomcat.TomcatConnectorCustomizer;
import org.springframework.boot.web.embedded.tomcat.TomcatServletWebServerFactory;
import org.springframework.boot.web.servlet.server.ConfigurableServletWebServerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WebServerConfiguration {

	@Bean
	public ConfigurableServletWebServerFactory webServerFactory() {
		TomcatServletWebServerFactory tomcatServletWebServerFactory = new TomcatServletWebServerFactory();
		tomcatServletWebServerFactory.setPort(11020);
		tomcatServletWebServerFactory.addConnectorCustomizers(new BncTomcatConnectorCustomizer());
		return tomcatServletWebServerFactory;
	}

	class BncTomcatConnectorCustomizer implements TomcatConnectorCustomizer {
		@Override
		public void customize(Connector connector) {
			Http11NioProtocol protocolHandler = (Http11NioProtocol)connector.getProtocolHandler();
			protocolHandler.setMaxThreads(1600);
			protocolHandler.setMinSpareThreads(36);
			protocolHandler.setConnectionTimeout(11000);
		}
	}
}
