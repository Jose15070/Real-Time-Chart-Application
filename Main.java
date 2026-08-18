package com.flames;

import com.flames.bot.BotService;
import com.flames.service.FlamesService;
import com.flames.storage.DataStore;
import com.flames.web.WebServer;

public class Main {
    public static void main(String[] args) throws Exception {
        DataStore dataStore = new DataStore();
        BotService botService = new BotService(dataStore);
        botService.seedBots();
        FlamesService flamesService = new FlamesService(dataStore, botService);
        WebServer webServer = new WebServer(flamesService, WebServer.DEFAULT_PORT);
        webServer.start();
        WebServer.openBrowser();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            webServer.stop();
            botService.shutdown();
        }));
        Thread.currentThread().join();
    }
}
