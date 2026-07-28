import axiosInstance from './axiosInstance';

export const createGroup = (data) => {
    return axiosInstance.post('/groups', data);
};

export const getMyGroups = () => {
    return axiosInstance.get('/groups');
};

export const getGroup = (groupId) => {
    return axiosInstance.get(`/groups/${groupId}`);
};

export const addMember = (groupId, data) => {
    return axiosInstance.post(`/groups/${groupId}/members`, data);
};

export const removeMember = (groupId, userId) => {
    return axiosInstance.delete(`/groups/${groupId}/members/${userId}`);
};

export const leaveGroup = (groupId) => {
    return axiosInstance.post(`/groups/${groupId}/leave`);
};

export const getSettlement = (groupId) => {
    return axiosInstance.get(`/groups/${groupId}/settlement`);
};

export const getBalances = (groupId) => {
    return axiosInstance.get(`/groups/${groupId}/balances`);
};