import axiosInstance from './axiosInstance';

export const addExpense = (groupId, data) => {
    return axiosInstance.post(`/groups/${groupId}/expenses`, data);
};

export const getGroupExpenses = (groupId) => {
    return axiosInstance.get(`/groups/${groupId}/expenses`);
};

export const updateExpense = (groupId, expenseId, data) => {
    return axiosInstance.put(`/groups/${groupId}/expenses/${expenseId}`, data);
};

export const deleteExpense = (groupId, expenseId) => {
    return axiosInstance.delete(`/groups/${groupId}/expenses/${expenseId}`);
};