/*
 * Copyright (c) 2026 Ramjee Prasad
 * Licensed under a custom Non-Commercial, Attribution, Share-Alike License.
 * See the LICENSE file in the project root for full license information.
 *
 * Project: anonet-client
 * Package: com.anonet.anonetclient
 * Created by: Ashish Kushwaha on 19-01-2026 14:30
 * File: Launcher.java
 *
 * This source code is intended for educational and non-commercial purposes only.
 * Redistribution and use in source and binary forms, with or without modification,
 * are permitted provided that the following conditions are met:
 *   - Attribution must be given to the original author.
 *   - The code must be shared under the same license.
 *   - Commercial use is strictly prohibited.
 *
 */

package com.anonet.anonetclient;

import com.anonet.anonetclient.ui.AnonetApplication;
import javafx.application.Application;

public class Launcher {

    public static void main(String[] args) {
        Application.launch(AnonetApplication.class, args);
    }
}
