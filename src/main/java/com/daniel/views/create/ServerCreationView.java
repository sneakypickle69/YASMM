package com.daniel.views.create;

import com.daniel.components.settings.ServerSettingsMenu;
import com.daniel.utils.docker.AwesomeDockerClient;
import com.daniel.utils.ports.PortUtils;
import com.github.dockerjava.api.DockerClient;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.Route;

@Route("create")
@StyleSheet("views/server-creation-view.css")
public class ServerCreationView extends VerticalLayout {
	TextField serverNameField;
	TextField portField;
	ServerSettingsMenu settingsMenu;
	DockerClient dockerClient;

    public ServerCreationView() {
		initServerNameTextField();
		initPortTextField();
		initServerSettingsMenu();
		dockerClient = AwesomeDockerClient.buildDockerClient();

        add(serverNameField, portField, settingsMenu, createCreateButton());
    }

	private void initServerSettingsMenu() {
		settingsMenu = new ServerSettingsMenu();
		settingsMenu.addClassName("server-settings-menu");
	}

    private void initServerNameTextField() {
		serverNameField = new TextField("Server Name:");

		String validRegex = "[a-zA-Z0-9][a-zA-Z0-9_.-]+";

		serverNameField.addClassName("server-name-text-field");
		serverNameField.setRequired(true);
		serverNameField.setPattern(validRegex);
		serverNameField.setPlaceholder("MyAwesomeServer");
		serverNameField.setValueChangeMode(ValueChangeMode.EAGER);
		serverNameField.addValueChangeListener(event -> {
			if (event.getValue().contains(" ")) {
				serverNameField.setErrorMessage("Name cannot include space");
			} else if (!event.getValue().substring(0, 1).matches("[a-zA-Z0-9]"))  {
				serverNameField.setErrorMessage("Name can't begin with a special character");
			} else if (event.getValue().length() == 1) {
				serverNameField.setErrorMessage("Name must be at least two characters");
			} else {
				serverNameField.setErrorMessage("Name should only contain letters, numbers or . - _");
			}
		});
	}

	private void initPortTextField() {
		portField = new TextField("Port:");

		portField.addClassName("port-text-field");
		portField.setRequired(true);
		portField.setValue(String.valueOf(PortUtils.findFreePort()));
		portField.setTooltipText("It is not recommended to change this number, unless you know what you are doing.");
		portField.setPattern("\\d+");
	}

	private Button createCreateButton() {
		Button button = new Button("Create", VaadinIcon.PLUS.create(), _ -> createServer());

		button.addClassName("create-button");

		return button;
	}

	private void createServer() {
		String image = "itzg/minecraft-server:latest";

		try {
			String containerId = AwesomeDockerClient.createContainer(dockerClient,
					image,
					serverNameField.getValue(),
					25565,
					Integer.parseInt(portField.getValue()),
					settingsMenu.getEnvironmentVariables()
			);
		} catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
	}
}
