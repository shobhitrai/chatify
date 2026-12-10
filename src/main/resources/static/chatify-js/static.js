
$(document).on('click', '.clear-history-btn', function () {
    if(!chatOpenIsChatAvailable)
        return;
    $('#clear-chat-modal').modal('show');
});

$(document).on('click', '#clear-chat-confirm', function () {
    $('#clear-chat-modal').modal('hide');
    const payload = {
        "contactId": chatOpenUserId
    }
    const socketReq = {
        "type": "clearChat",
        "payload": payload
    }
    webSocket.send(JSON.stringify(socketReq));
});

$(document).on('click', '.block-contact-btn', function () {
    const payload = {
        "contactId": chatOpenUserId
    }
    const socketReq = {
        "type": "blockContact",
        "payload": payload
    }
    webSocket.send(JSON.stringify(socketReq));
});




