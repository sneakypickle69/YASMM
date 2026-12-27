package com.daniel.views.create;

import com.daniel.components.settings.ServerSettingsMenu;
import com.daniel.utils.docker.AwesomeDockerClient;
import com.daniel.utils.ports.PortUtils;
import com.github.dockerjava.api.DockerClient;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.Route;

import java.io.Serializable;

@Route("create")
@StyleSheet("views/server-creation-view.css")
public class ServerCreationView extends VerticalLayout {
	TextField serverNameField;
	IntegerField portField;
	ServerSettingsMenu settingsMenu;
	Button createButton;
	DockerClient dockerClient;
	private final Binder<ServerDetails> binder = new Binder<>();

    public ServerCreationView() {
		initServerNameTextField();
		initPortTextField();
		initServerSettingsMenu();
		initCreateButton();
		initBinder();
		dockerClient = AwesomeDockerClient.buildDockerClient();

        add(serverNameField, portField, settingsMenu, createButton);
    }

	private void initServerSettingsMenu() {
		settingsMenu = new ServerSettingsMenu();
		settingsMenu.addClassName("server-settings-menu");
	}

    private void initServerNameTextField() {
		serverNameField = new TextField("Server Name:");

		serverNameField.addClassName("server-name-text-field");
		serverNameField.setPlaceholder("MyAwesomeServer");
		serverNameField.setValueChangeMode(ValueChangeMode.EAGER);
	}

	private void initPortTextField() {
		portField = new IntegerField("Port:");

		portField.addClassName("port-text-field");
		portField.setTooltipText("It is not recommended to change this number, unless you know what you are doing.");
		portField.setValueChangeMode(ValueChangeMode.EAGER);
	}

	private void initCreateButton() {
		createButton = new Button("Create", VaadinIcon.PLUS.create(), _ -> createServer());
		createButton.addClassName("create-button");
	}

	private void initBinder() {
		binder.forField(serverNameField)
				.asRequired("Name is required")
				.withValidator(name -> !name.contains(" "), "Name cannot include space")
				.withValidator(name -> name.matches("[a-zA-Z0-9].*"), "Name can't begin with a special character")
				.withValidator(name -> name.length() >= 2, "Name must be at least two characters")
				.withValidator(name -> name.matches("[a-zA-Z0-9_.-]+"),
						"Name should only contain letters, numbers or . - _")
				.bind(details -> details.name, (details, name) -> details.name = name);

		binder.forField(portField)
				.asRequired("Port is required")
				.withValidator(port -> port >= 1 && port <= 65535, "Port must be between 1 and 65535")
				.bind(details -> details.port, (details, port) -> details.port = port);

		ServerDetails details = new ServerDetails();
		details.port = PortUtils.findFreePort();
		binder.setBean(details);

		binder.addStatusChangeListener(_ -> createButton.setEnabled(binder.isValid()));
		createButton.setEnabled(binder.isValid());
	}

	private void createServer() {
		ServerDetails details = binder.getBean();
		String image = "itzg/minecraft-server:latest";

		try {
			String containerId = AwesomeDockerClient.createContainer(dockerClient,
					image,
					details.name,
					25565,
					details.port,
					settingsMenu.getEnvironmentVariables()
			);
		} catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
	}

	private static class ServerDetails implements Serializable {
		private String name = "";
		private int port;
	}
}
