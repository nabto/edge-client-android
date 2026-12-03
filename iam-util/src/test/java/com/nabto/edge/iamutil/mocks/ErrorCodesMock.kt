package com.nabto.edge.iamutil.mocks

import com.nabto.edge.client.ErrorCodes
import com.nabto.edge.client.impl.NativeErrorCodes
import io.mockk.every
import io.mockk.mockkStatic

class ErrorCodesMock {
}

fun mockErrorCodes2() {
    mockErrorCodes()

    mockkStatic(ErrorCodes::class)
    every { ErrorCodes.OK } returns 0
    every { ErrorCodes.ABORTED } returns 1;
    every { ErrorCodes.BAD_RESPONSE } returns 3;
    every { ErrorCodes.CLOSED } returns 5;
    every { ErrorCodes.DNS } returns 6;
    every { ErrorCodes.END_OF_FILE } returns 7;
    every { ErrorCodes.FORBIDDEN } returns 8;
    every { ErrorCodes.FUTURE_NOT_RESOLVED } returns 9;
    every { ErrorCodes.INVALID_ARGUMENT } returns 10;
    every { ErrorCodes.INVALID_STATE } returns 11;
    every { ErrorCodes.NOT_CONNECTED } returns 12;
    every { ErrorCodes.NOT_FOUND } returns 13;
    every { ErrorCodes.NOT_IMPLEMENTED } returns 14;
    every { ErrorCodes.NO_CHANNELS } returns 15;
    every { ErrorCodes.NO_DATA } returns 16;
    every { ErrorCodes.OPERATION_IN_PROGRESS } returns 17;
    every { ErrorCodes.PARSE } returns 18;
    every { ErrorCodes.PORT_IN_USE } returns 19;
    every { ErrorCodes.STOPPED } returns 20;
    every { ErrorCodes.TIMEOUT } returns 21;
    every { ErrorCodes.UNKNOWN } returns 22;
    every { ErrorCodes.NONE } returns 23;
    every { ErrorCodes.NOT_ATTACHED } returns 24;
    every { ErrorCodes.TOKEN_REJECTED } returns 25;
    every { ErrorCodes.COULD_BLOCK } returns 26;
    every { ErrorCodes.UNAUTHORIZED } returns 27;
    every { ErrorCodes.TOO_MANY_REQUESTS } returns 28;
    every { ErrorCodes.UNKNOWN_PRODUCT_ID } returns 29;
    every { ErrorCodes.UNKNOWN_DEVICE_ID } returns 30;
    every { ErrorCodes.UNKNOWN_SERVER_KEY } returns 31;
    every { ErrorCodes.CONNECTION_REFUSED } returns 32;
    every { ErrorCodes.INTERNAL_ERROR } returns 35;
}

fun mockErrorCodes() {
    mockkStatic(NativeErrorCodes::class)
    every { NativeErrorCodes.getOK() } returns 0;
    every { NativeErrorCodes.getABORTED() } returns 1;
    every { NativeErrorCodes.getBAD_RESPONSE() } returns 3;
//every { NativeErrorCodes.getBAD_REQUEST() } returns 4;
    every { NativeErrorCodes.getCLOSED() } returns 5;
    every { NativeErrorCodes.getDNS() } returns 6;
    every { NativeErrorCodes.getEND_OF_FILE() } returns 7;
    every { NativeErrorCodes.getFORBIDDEN() } returns 8;
    every { NativeErrorCodes.getFUTURE_NOT_RESOLVED() } returns 9;
    every { NativeErrorCodes.getINVALID_ARGUMENT() } returns 10;
    every { NativeErrorCodes.getINVALID_STATE() } returns 11;
    every { NativeErrorCodes.getNOT_CONNECTED() } returns 12;
    every { NativeErrorCodes.getNOT_FOUND() } returns 13;
    every { NativeErrorCodes.getNOT_IMPLEMENTED() } returns 14;
    every { NativeErrorCodes.getNO_CHANNELS() } returns 15;
    every { NativeErrorCodes.getNO_DATA() } returns 16;
    every { NativeErrorCodes.getOPERATION_IN_PROGRESS() } returns 17;
    every { NativeErrorCodes.getPARSE() } returns 18;
    every { NativeErrorCodes.getPORT_IN_USE() } returns 19;
    every { NativeErrorCodes.getSTOPPED() } returns 20;
    every { NativeErrorCodes.getTIMEOUT() } returns 21;
    every { NativeErrorCodes.getUNKNOWN() } returns 22;
    every { NativeErrorCodes.getNONE() } returns 23;
    every { NativeErrorCodes.getNOT_ATTACHED() } returns 24;
    every { NativeErrorCodes.getTOKEN_REJECTED() } returns 25;
    every { NativeErrorCodes.getCOULD_BLOCK() } returns 26;
    every { NativeErrorCodes.getUNAUTHORIZED() } returns 27;
    every { NativeErrorCodes.getTOO_MANY_REQUESTS() } returns 28;
    every { NativeErrorCodes.getUNKNOWN_PRODUCT_ID() } returns 29;
    every { NativeErrorCodes.getUNKNOWN_DEVICE_ID() } returns 30;
    every { NativeErrorCodes.getUNKNOWN_SERVER_KEY() } returns 31;
    every { NativeErrorCodes.getCONNECTION_REFUSED() } returns 32;
//every { NativeErrorCodes.getDEVICE_INTERNAL_ERROR() } returns 33;
//every { NativeErrorCodes.getPRIVILEGED_PORT() } returns 34;
    every { NativeErrorCodes.getINTERNAL_ERROR() } returns 35;
}
